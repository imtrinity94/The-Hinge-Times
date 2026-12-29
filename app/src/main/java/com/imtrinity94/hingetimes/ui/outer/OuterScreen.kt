@file:OptIn(ExperimentalWindowApi::class)

package com.imtrinity94.hingetimes.ui.outer

import android.util.Log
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Whether the phone lets the app draw on its outer screen while the inner one is in use. */
enum class OuterOffer { UNSUPPORTED, NOT_NOW, READY }

/**
 * Puts a page on a foldable's outer screen while the paper is read on the inner one ("dual-screen mode").
 *
 * Whether this works is up to the phone's maker: the phone is asked, and nothing happens where it says no.
 * The page is only up while the activity is visible.
 */
class OuterScreen(private val activity: ComponentActivity, private val content: @Composable () -> Unit) {

    private val _offer = MutableStateFlow(OuterOffer.UNSUPPORTED)
    val offer: StateFlow<OuterOffer> = _offer.asStateFlow()

    private val controller = runCatching { WindowAreaController.getOrCreate() }.getOrNull()
    private var info: WindowAreaInfo? = null
    private var visible = false
    private var wanted = false

    /** The page that was asked for, whether or not it is up yet. Kept after the phone ends it, so it isn't forced back. */
    private var request: Request? = null

    fun start() {
        val areas = controller ?: return
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.STARTED) {
                visible = true
                try {
                    areas.windowAreaInfos.collect { all ->
                        info = all.firstOrNull { it.type == WindowAreaInfo.Type.TYPE_REAR_FACING }
                        _offer.value = read(info)
                        update()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "The phone's outer screen can't be read", e)
                } finally {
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
        if (!wanted || !visible) {
            request?.end()
            request = null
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
                session.setContentView(
                    ComposeView(session.context).apply {
                        // A window of its own, so it has to be told whose lifecycle it follows.
                        setViewTreeLifecycleOwner(activity)
                        setViewTreeSavedStateRegistryOwner(activity)
                        setContent { content() }
                    },
                )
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

    private companion object { const val TAG = "OuterScreen" }
}
