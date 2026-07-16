package com.bluex.data.repo

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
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
    private val contentResolver = context.contentResolver
    private val _songSort = MutableStateFlow(readSongSort())
    private val _reduceMotion = MutableStateFlow(readEffectiveReduceMotion())

    val songSort: StateFlow<SongSort> = _songSort
    val reduceMotion: StateFlow<Boolean> = _reduceMotion

    init {
        contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    _reduceMotion.value = readEffectiveReduceMotion()
                }
            },
        )
    }

    fun setSongSort(sort: SongSort) {
        preferences.edit().putString(KEY_SONG_SORT, sort.name).apply()
        _songSort.value = sort
    }

    fun setReduceMotion(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_REDUCE_MOTION, enabled).apply()
        _reduceMotion.value = readEffectiveReduceMotion()
    }

    private fun readSongSort(): SongSort {
        val stored = preferences.getString(KEY_SONG_SORT, null)
        return songSortPreference(stored)
    }

    private fun readUserReduceMotion(): Boolean {
        return preferences.getBoolean(KEY_REDUCE_MOTION, false)
    }

    private fun readEffectiveReduceMotion(): Boolean {
        return effectiveReduceMotion(
            userReduceMotion = readUserReduceMotion(),
            animatorDurationScale = Settings.Global.getFloat(
                contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                DEFAULT_ANIMATOR_DURATION_SCALE,
            ),
        )
    }

    private companion object {
        const val KEY_SONG_SORT = "song_sort"
        const val KEY_REDUCE_MOTION = "reduce_motion"
        const val DEFAULT_ANIMATOR_DURATION_SCALE = 1f
    }
}

internal fun effectiveReduceMotion(userReduceMotion: Boolean, animatorDurationScale: Float): Boolean {
    return userReduceMotion || !animatorDurationScale.isFinite() || animatorDurationScale <= 0f
}

internal fun songSortPreference(stored: String?): SongSort {
    return stored?.let { runCatching { SongSort.valueOf(it) }.getOrNull() } ?: SongSort.TITLE
}
