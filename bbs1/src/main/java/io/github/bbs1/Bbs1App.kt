package io.github.bbs1

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import io.github.bbs1.di.AppContainer
import io.github.bbs1.di.DefaultAppContainer

class Bbs1App :
    Application(),
    SingletonImageLoader.Factory {
    /** The one place the dependency graph is built. Everything else receives it. */
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }

    /**
     * The app's own [ImageLoader], and the reason avatars and post images appear at all.
     *
     * Coil 3 ships no network fetcher in `coil-core`: `coil-network-okhttp` is a separate artifact,
     * and a loader without it does not fail an `https://` request — it resolves it to nothing, with
     * no error for [coil3.compose.AsyncImage]'s `onError` to report. So an app that draws remote
     * images and never installs a loader shows empty frames and looks like a layout bug. Registering
     * the fetcher here is what closes that gap; the default singleton loader would not have one.
     *
     * The client is the container's rather than a second one of Coil's own, so images share the
     * connection pool and timeouts with the API calls that go to the same hosts. Resolved lazily
     * inside the lambda because Coil may build this loader from any thread, at whatever point the
     * first image is requested.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader
            .Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { container.okHttpClient })) }
            .crossfade(true)
            .build()
}
