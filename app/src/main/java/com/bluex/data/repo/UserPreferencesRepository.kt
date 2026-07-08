package com.bluex.data.repo

import android.content.Context
import com.bluex.data.model.SongSort
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val preferences = context.getSharedPreferences("bluex_preferences", Context.MODE_PRIVATE)
    private val _songSort = MutableStateFlow(readSongSort())

    val songSort: StateFlow<SongSort> = _songSort

    fun setSongSort(sort: SongSort) {
        preferences.edit().putString(KEY_SONG_SORT, sort.name).apply()
        _songSort.value = sort
    }

    private fun readSongSort(): SongSort {
        val stored = preferences.getString(KEY_SONG_SORT, null)
        return stored?.let { runCatching { SongSort.valueOf(it) }.getOrNull() } ?: SongSort.TITLE
    }

    private companion object {
        const val KEY_SONG_SORT = "song_sort"
    }
}
