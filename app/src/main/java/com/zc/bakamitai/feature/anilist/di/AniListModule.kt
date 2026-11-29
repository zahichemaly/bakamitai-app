package com.zc.bakamitai.feature.anilist.di

import android.content.Context
import androidx.room.Room
import com.zc.bakamitai.feature.anilist.data.local.ANILIST_DATABASE_NAME
import com.zc.bakamitai.feature.anilist.data.local.AniListDatabase
import com.zc.bakamitai.feature.anilist.data.local.AniListMatchDao
import com.zc.bakamitai.feature.anilist.data.local.AniListMediaDao
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/** Registers the AniList feature's annotated classes, and the Room database and DAOs it doesn't own. */
@Module
@ComponentScan("com.zc.bakamitai.feature.anilist")
class AniListModule {

    @Single
    fun aniListDatabase(context: Context): AniListDatabase =
        Room.databaseBuilder<AniListDatabase>(context, ANILIST_DATABASE_NAME).build()

    @Single
    fun aniListMatchDao(database: AniListDatabase): AniListMatchDao = database.matchDao()

    @Single
    fun aniListMediaDao(database: AniListDatabase): AniListMediaDao = database.mediaDao()
}
