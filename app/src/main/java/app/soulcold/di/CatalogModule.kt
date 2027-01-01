package app.soulcold.di

import android.content.Context
import androidx.room.Room
import app.soulcold.catalog.CATALOG_FILE
import app.soulcold.catalog.CatalogDao
import app.soulcold.catalog.CatalogDatabase
import app.soulcold.catalog.DiskFreeSpace
import app.soulcold.catalog.FavouritesDao
import app.soulcold.catalog.FreeSpace
import app.soulcold.catalog.GuardedOpenHelperFactory
import app.soulcold.catalog.OnlineDao
import app.soulcold.catalog.SourceDao
import app.soulcold.catalog.UpgradeGuard
import app.soulcold.catalog.UserDao
import app.soulcold.catalog.WorkDao
import app.soulcold.catalog.catalogSetup
import app.soulcold.listening.ListeningDao
import app.soulcold.offline.DownloadDao
import app.soulcold.server.CopyDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CatalogModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context, guard: UpgradeGuard): CatalogDatabase =
        Room.databaseBuilder(context, CatalogDatabase::class.java, CATALOG_FILE)
            .openHelperFactory(GuardedOpenHelperFactory(guard))
            .catalogSetup()
            .build()

    @Provides
    fun freeSpace(disk: DiskFreeSpace): FreeSpace = disk

    @Provides
    fun workDao(db: CatalogDatabase): WorkDao = db.workDao()

    @Provides
    fun copyDao(db: CatalogDatabase): CopyDao = db.copyDao()

    @Provides
    fun listeningDao(db: CatalogDatabase): ListeningDao = db.listeningDao()

    @Provides
    fun dao(db: CatalogDatabase): CatalogDao = db.dao()

    @Provides
    fun userDao(db: CatalogDatabase): UserDao = db.userDao()

    @Provides
    fun favouritesDao(db: CatalogDatabase): FavouritesDao = db.favouritesDao()

    @Provides
    fun sourceDao(db: CatalogDatabase): SourceDao = db.sourceDao()

    @Provides
    fun onlineDao(db: CatalogDatabase): OnlineDao = db.onlineDao()

    @Provides
    fun downloadDao(db: CatalogDatabase): DownloadDao = db.downloadDao()
}
