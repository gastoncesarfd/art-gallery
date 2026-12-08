package com.gastoncesarfd.artgallery

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.gastoncesarfd.artgallery.data.remote.USER_AGENT
import com.gastoncesarfd.artgallery.di.AppContainer
import okhttp3.OkHttpClient

class ArtApplication : Application(), ImageLoaderFactory {
    val container by lazy { AppContainer() }

    /** Coil con User-Agent propio: Wikimedia Commons rechaza clientes anónimos. */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient(
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
                    }
                    .build()
            )
            .crossfade(true)
            .build()
}
