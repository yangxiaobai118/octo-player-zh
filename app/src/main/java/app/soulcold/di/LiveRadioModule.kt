package app.soulcold.di

import app.soulcold.BuildConfig
import app.soulcold.connection.phoneTls
import app.soulcold.liveradio.RadioBrowser
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LiveRadioModule {
    // The Radio Browser catalog, asked with the app's name. Its client
    // shares the app's connections and threads but none of what the app
    // adds for its servers (their headers, certificates and checks), since
    // the catalog is not one of them.
    @Provides
    @Singleton
    fun radioBrowser(http: OkHttpClient): RadioBrowser = RadioBrowser(
        OkHttpClient.Builder()
            .connectionPool(http.connectionPool)
            .dispatcher(http.dispatcher)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .phoneTls()
            .build(),
        "SoulCold/${BuildConfig.VERSION_NAME} (Android)",
    )
}
