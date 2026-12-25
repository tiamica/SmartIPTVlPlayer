package com.example

import android.content.Context
import com.example.data.local.NovaTvDatabase
import com.example.data.local.PlayerPreferencesStore
import com.example.data.network.M3uPlaylistFetcher
import com.example.data.network.XmltvEpgFetcher
import com.example.data.network.XtreamClient
import com.example.data.repository.IptvRepository
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    val database: NovaTvDatabase = NovaTvDatabase.getInstance(context)
    val preferencesStore: PlayerPreferencesStore = PlayerPreferencesStore(context)
    val xtreamClient: XtreamClient = XtreamClient(httpClient)
    val m3uFetcher: M3uPlaylistFetcher = M3uPlaylistFetcher(httpClient)
    val xmltvFetcher: XmltvEpgFetcher = XmltvEpgFetcher(httpClient)

    val repository: IptvRepository = IptvRepository(
        database = database,
        xtreamClient = xtreamClient,
        m3uFetcher = m3uFetcher,
        xmltvFetcher = xmltvFetcher,
        prefsStore = preferencesStore
    )
}
