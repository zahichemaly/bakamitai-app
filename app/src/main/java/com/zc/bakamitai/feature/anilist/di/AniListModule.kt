package com.zc.bakamitai.feature.anilist.di

import android.content.Context
import androidx.room.Room
import com.zc.bakamitai.feature.anilist.data.local.ANILIST_DATABASE_NAME
import com.zc.bakamitai.feature.anilist.data.local.AniListDao
import com.zc.bakamitai.feature.anilist.data.local.AniListDatabase
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/** Registers the AniList feature's annotated classes, and the Room database and DAO it doesn't own. */
@Module
@ComponentScan("com.zc.bakamitai.feature.anilist")
class AniListModule {

    @Single
    fun aniListDatabase(context: Context): AniListDatabase =
        Room.databaseBuilder<AniListDatabase>(context, ANILIST_DATABASE_NAME).build()

    @Single
    fun aniListDao(database: AniListDatabase): AniListDao = database.aniListDao()
}
