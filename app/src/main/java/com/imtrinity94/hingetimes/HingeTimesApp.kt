package com.imtrinity94.hingetimes

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory

class HingeTimesApp : Application(), ImageLoaderFactory {
    /** Pictures stay on the phone once downloaded, even when a site asks for them to be fetched again each time. */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this).respectCacheHeaders(false).build()
}
