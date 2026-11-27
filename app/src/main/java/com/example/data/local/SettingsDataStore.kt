package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.DuaFontOption
import com.example.domain.model.VideoQualityOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.noorDataStore: DataStore<Preferences> by preferencesDataStore(name = "noor_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_RECITER_ID = stringPreferencesKey("default_reciter_id")
        val DEFAULT_FONT = stringPreferencesKey("default_font")
        val DEFAULT_SIGNATURE = stringPreferencesKey("default_signature")
        val DEFAULT_RATIO = stringPreferencesKey("default_ratio")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val DEFAULT_FPS = intPreferencesKey("default_fps")
        val DEFAULT_MAIN_VOLUME = floatPreferencesKey("default_main_volume")
        val DEFAULT_FADE_IN_MS = longPreferencesKey("default_fade_in_ms")
        val DEFAULT_FADE_OUT_MS = longPreferencesKey("default_fade_out_ms")
        val ACTIVE_PROJECT_ID = stringPreferencesKey("active_project_id")
    }

    val settingsFlow: Flow<AppSettings> = context.noorDataStore.data.map { prefs ->
        AppSettings(
            languageCode = prefs[Keys.LANGUAGE] ?: "ar",
            themeModeId = prefs[Keys.THEME_MODE] ?: "luxury_navy",
            defaultReciterId = prefs[Keys.DEFAULT_RECITER_ID],
            defaultFontId = prefs[Keys.DEFAULT_FONT] ?: DuaFontOption.AMIRI.id,
            defaultSignature = prefs[Keys.DEFAULT_SIGNATURE] ?: "noor.aldua.official",
            defaultAspectRatioId = prefs[Keys.DEFAULT_RATIO] ?: AspectRatioOption.RATIO_9_16.id,
            defaultQualityId = prefs[Keys.DEFAULT_QUALITY] ?: VideoQualityOption.P1080.id,
            defaultFps = prefs[Keys.DEFAULT_FPS] ?: 30,
            defaultMainVolume = prefs[Keys.DEFAULT_MAIN_VOLUME] ?: 1.0f,
            defaultFadeInMs = prefs[Keys.DEFAULT_FADE_IN_MS] ?: 500L,
            defaultFadeOutMs = prefs[Keys.DEFAULT_FADE_OUT_MS] ?: 800L,
        )
    }

    val activeProjectIdFlow: Flow<String?> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_PROJECT_ID]
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.noorDataStore.edit { prefs ->
            val current = AppSettings(
                languageCode = prefs[Keys.LANGUAGE] ?: "ar",
                themeModeId = prefs[Keys.THEME_MODE] ?: "luxury_navy",
                defaultReciterId = prefs[Keys.DEFAULT_RECITER_ID],
                defaultFontId = prefs[Keys.DEFAULT_FONT] ?: DuaFontOption.AMIRI.id,
                defaultSignature = prefs[Keys.DEFAULT_SIGNATURE] ?: "noor.aldua.official",
                defaultAspectRatioId = prefs[Keys.DEFAULT_RATIO] ?: AspectRatioOption.RATIO_9_16.id,
                defaultQualityId = prefs[Keys.DEFAULT_QUALITY] ?: VideoQualityOption.P1080.id,
                defaultFps = prefs[Keys.DEFAULT_FPS] ?: 30,
                defaultMainVolume = prefs[Keys.DEFAULT_MAIN_VOLUME] ?: 1.0f,
                defaultFadeInMs = prefs[Keys.DEFAULT_FADE_IN_MS] ?: 500L,
                defaultFadeOutMs = prefs[Keys.DEFAULT_FADE_OUT_MS] ?: 800L,
            )
            val updated = transform(current)
            prefs[Keys.LANGUAGE] = updated.languageCode
            prefs[Keys.THEME_MODE] = updated.themeModeId
            if (updated.defaultReciterId != null) {
                prefs[Keys.DEFAULT_RECITER_ID] = updated.defaultReciterId
            } else {
                prefs.remove(Keys.DEFAULT_RECITER_ID)
            }
            prefs[Keys.DEFAULT_FONT] = updated.defaultFontId
            prefs[Keys.DEFAULT_SIGNATURE] = updated.defaultSignature
            prefs[Keys.DEFAULT_RATIO] = updated.defaultAspectRatioId
            prefs[Keys.DEFAULT_QUALITY] = updated.defaultQualityId
            prefs[Keys.DEFAULT_FPS] = updated.defaultFps
            prefs[Keys.DEFAULT_MAIN_VOLUME] = updated.defaultMainVolume
            prefs[Keys.DEFAULT_FADE_IN_MS] = updated.defaultFadeInMs
            prefs[Keys.DEFAULT_FADE_OUT_MS] = updated.defaultFadeOutMs
        }
    }

    suspend fun setActiveProjectId(projectId: String?) {
        context.noorDataStore.edit { prefs ->
            if (projectId == null) prefs.remove(Keys.ACTIVE_PROJECT_ID)
            else prefs[Keys.ACTIVE_PROJECT_ID] = projectId
        }
    }
}
