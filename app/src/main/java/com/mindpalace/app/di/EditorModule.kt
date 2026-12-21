package com.mindpalace.app.di

import android.content.Context
import androidx.room.Room
import com.mindpalace.app.data.local.DraftDatabase
import com.mindpalace.app.data.local.RoomDraftStore
import com.mindpalace.app.domain.editor.DraftStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object EditorModule {

    @Provides
    @Singleton
    fun provideDraftStore(@ApplicationContext context: Context): DraftStore {
        val database =
            Room.databaseBuilder(context, DraftDatabase::class.java, "editor_drafts.db").build()
        return RoomDraftStore(database.drafts())
    }
}
