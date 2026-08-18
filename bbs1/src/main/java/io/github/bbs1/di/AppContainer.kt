package io.github.bbs1.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import io.github.bbs1.data.InstanceRepository
import io.github.bbs1.net.Bbs1Api
import io.github.bbs1.net.Bbs1ApiClient
import io.github.plaza.core.AppDispatchers
import okhttp3.OkHttpClient

/** The one place the dependency graph is built. Everything else receives it. */
interface AppContainer {
    val instanceRepository: InstanceRepository
    val api: Bbs1Api

    /** Also what Coil fetches images with; see the note on the implementation below. */
    val okHttpClient: OkHttpClient
}

// A property delegate on Context so exactly one DataStore exists per file, per process — the
// factory throws on the second instance over the same file.
private val Context.instancesDataStore by preferencesDataStore(name = "instances")

// The login tokens, deliberately a separate file: the backup rules exclude this one by name and
// keep the site list above. See res/xml/bbs1_data_extraction_rules.xml.
private val Context.sessionsDataStore by preferencesDataStore(name = "sessions")

class DefaultAppContainer(context: Context) : AppContainer {
    override val instanceRepository =
        InstanceRepository(context.instancesDataStore, context.sessionsDataStore)

    // One client for every site: OkHttp pools connections per host on its own, and the sites share
    // nothing else (no cookies, no auth yet). The defaults — 10s connect/read — fit self-hosted
    // forums; tune here, once, if they ever don't.
    //
    // A property rather than an argument built in place because Coil's network fetcher needs one
    // too, and avatars and API calls go to the same hosts: sharing it means one connection pool and
    // one set of timeouts instead of two that have to be kept in agreement. See `Bbs1App`.
    override val okHttpClient = OkHttpClient()

    override val api: Bbs1Api = Bbs1ApiClient(okHttpClient, AppDispatchers())
}
