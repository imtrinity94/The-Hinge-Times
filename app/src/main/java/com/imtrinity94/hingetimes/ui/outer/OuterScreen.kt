@file:OptIn(ExperimentalWindowApi::class)

package com.imtrinity94.hingetimes.ui.outer

import android.app.Presentation
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.window.area.WindowAreaCapability
import androidx.window.area.WindowAreaController
import androidx.window.area.WindowAreaInfo
import androidx.window.area.WindowAreaPresentationSessionCallback
import androidx.window.area.WindowAreaSessionPresenter
import androidx.window.core.ExperimentalWindowApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Whether the phone lets the app draw on its outer screen while the inner one is in use. */
enum class OuterOffer {
    UNSUPPORTED, NOT_NOW, READY,

    /** Not offered the usual way, but the phone lists its outer screen as a second display, which may or may not show the page. */
    MAYBE,
}

/**
 * Puts a page on a foldable's outer screen while the paper is read on the inner one ("dual-screen mode").
 *
 * Where the phone doesn't offer that, but lists a second built-in display, the page is put on that display instead.
 * Whether either works is up to the phone's maker: the phone is asked, and nothing happens where it says no.
 * The page is only up while the activity is visible.
 */
class OuterScreen(private val activity: ComponentActivity, private val content: @Composable () -> Unit) {

    private val _offer = MutableStateFlow(OuterOffer.UNSUPPORTED)
    val offer: StateFlow<OuterOffer> = _offer.asStateFlow()

    private val controller = runCatching { WindowAreaController.getOrCreate() }.getOrNull()
    private var info: WindowAreaInfo? = null
    private val displays = activity.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    private var second: Presentation? = null
    /** A display that refused the page isn't asked again. */
    private var refused: Int? = null
    /** Whether the phone has answered about the usual way yet. Until then the other way waits. */
    private var answered = false
    private var visible = false
    private var wanted = false

    /** The page that was asked for, whether or not it is up yet. Kept after the phone ends it, so it isn't forced back. */
    private var request: Request? = null

    fun start() {
        answered = controller == null
        watchDisplays()
        val areas = controller ?: return
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    areas.windowAreaInfos.collect { all ->
                        info = all.firstOrNull { it.type == WindowAreaInfo.Type.TYPE_REAR_FACING }
                        answered = true
                        update()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "The phone's outer screen can't be read", e)
                    answered = true
                    update()
                }
            }
        }
    }

    /** Runs while the activity is visible: the page goes up and comes down with it. */
    private fun watchDisplays() {
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = update()
            override fun onDisplayRemoved(displayId: Int) = update()
            override fun onDisplayChanged(displayId: Int) = update()
        }
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.STARTED) {
                visible = true
                displays?.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
                update()
                try {
                    awaitCancellation()
                } finally {
                    displays?.unregisterDisplayListener(listener)
                    visible = false
                    update()
                }
            }
        }
    }

    /** Asks for the page to be up (or not). It appears as soon as the phone allows it. */
    fun show(on: Boolean) {
        wanted = on
        update()
    }

    private fun update() {
        val usual = read(info)
        val other = if (answered && usual == OuterOffer.UNSUPPORTED) secondDisplay() else null
        _offer.value = if (other != null) OuterOffer.MAYBE else usual
        if (!wanted || !visible || other == null || second?.display?.displayId != other.displayId) {
            second?.dismiss()
            second = null
        }
        if (!wanted || !visible) {
            request?.end()
            request = null
            return
        }
        if (other != null) {
            if (second == null) present(other)
            return
        }
        if (request != null || _offer.value != OuterOffer.READY) return
        val token = info?.token ?: return
        val r = Request()
        request = r
        try {
            controller?.presentContentOnWindowArea(token, activity, ContextCompat.getMainExecutor(activity), r)
        } catch (e: Exception) {
            Log.w(TAG, "The outer screen could not be used", e)
        }
    }

    /**
     * The phone's other built-in display, if it lists one. Never a television or monitor: the page isn't meant for those.
     * Samsung lists built-in displays under a category of its own.
     */
    private fun secondDisplay(): Display? {
        val all = displays ?: return null
        val here = ContextCompat.getDisplayOrDefault(activity).displayId
        val listed = runCatching {
            all.displays.toList() + all.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION) + all.getDisplays(SAMSUNG_BUILT_IN)
        }.getOrDefault(emptyList())
        return listed.distinctBy { it.displayId }.firstOrNull {
            it.displayId != here && it.displayId != Display.DEFAULT_DISPLAY && it.displayId != refused && it.isValid &&
                (it.name.contains("built-in", ignoreCase = true) || it.toString().contains("type INTERNAL"))
        }
    }

    private fun present(display: Display) {
        try {
            val page = Presentation(activity, display)
            // The paper on the inner screen keeps the keyboard, the Back button and the focus.
            page.window?.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            page.setContentView(view(page.context))
            page.setOnDismissListener { if (second === page) second = null }
            page.show()
            second = page
        } catch (e: Exception) {
            Log.w(TAG, "The second display refused the page", e)
            refused = display.displayId
            _offer.value = OuterOffer.UNSUPPORTED
        }
    }

    /** The page in a window of its own, so it has to be told whose lifecycle it follows. */
    private fun view(context: Context) = ComposeView(context).apply {
        setViewTreeLifecycleOwner(activity)
        setViewTreeSavedStateRegistryOwner(activity)
        setContent { content() }
    }

    private fun read(area: WindowAreaInfo?): OuterOffer =
        when (area?.getCapability(WindowAreaCapability.Operation.OPERATION_PRESENT_ON_AREA)?.status) {
            WindowAreaCapability.Status.WINDOW_AREA_STATUS_AVAILABLE,
            WindowAreaCapability.Status.WINDOW_AREA_STATUS_ACTIVE -> OuterOffer.READY
            WindowAreaCapability.Status.WINDOW_AREA_STATUS_UNAVAILABLE -> OuterOffer.NOT_NOW
            else -> OuterOffer.UNSUPPORTED
        }

    private inner class Request : WindowAreaPresentationSessionCallback {
        private var session: WindowAreaSessionPresenter? = null
        private var ended = false

        fun end() {
            ended = true
            runCatching { session?.close() }
            session = null
        }

        override fun onSessionStarted(session: WindowAreaSessionPresenter) {
            // Folded, switched off or left before the phone answered.
            if (ended) { runCatching { session.close() }; return }
            this.session = session
            try {
                session.setContentView(view(session.context))
            } catch (e: Exception) {
                Log.w(TAG, "The outer page could not be shown", e)
                end()
            }
        }

        override fun onSessionEnded(t: Throwable?) {
            if (t != null) Log.w(TAG, "The outer page was ended", t)
            session = null
        }

        override fun onContainerVisibilityChanged(isVisible: Boolean) = Unit
    }

    private companion object {
        const val TAG = "OuterScreen"
        const val SAMSUNG_BUILT_IN = "com.samsung.android.hardware.display.category.BUILTIN"
    }
}
