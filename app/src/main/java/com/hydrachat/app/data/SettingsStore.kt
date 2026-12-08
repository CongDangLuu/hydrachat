package com.hydrachat.app.data

import android.content.Context
import android.util.Log
import com.hydrachat.app.domain.HydrationMath
import com.hydrachat.app.domain.ReminderWindow
import com.hydrachat.app.domain.Persona
import com.hydrachat.app.domain.StoreCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class UserSettings(
    val isOnboarded: Boolean = false,
    val personaId: String = Persona.Bestie.id,
    val weightKg: Int = 60,
    val isAge55Plus: Boolean = false,
    // Values equal to the default are not stored, so changing this would silently move existing users' targets.
    val targetMl: Int = 2000,
    val cupMl: Int = 250,
    val wakeMinute: Int = 7 * 60,
    /** May be after midnight (e.g. 00:30); reminders still stop 2 hours before it. */
    val bedMinute: Int = 23 * 60,
    val skipWeekends: Boolean = false,
    /** 0 means "auto": derived from target, cup size and work hours. */
    val intervalMinutes: Int = 0,
    val isSoundEnabled: Boolean = true,
    val apiKey: String = "",
    val hiddenApps: Set<String> = DEFAULT_HIDDEN_APPS,
    val points: Int = 0,
    val ownedItems: Set<String> = setOf(StoreCatalog.DEFAULT_SKIN_ID),
    val skinId: String = StoreCatalog.DEFAULT_SKIN_ID,
    val activePacks: Set<String> = emptySet(),
    val claimedQuests: Set<String> = emptySet(),
    val nextReminderAt: Long = 0,
    /** Gemini praise of the last reminder, used once when the user logs the drink it asked for. */
    val pendingPraise: String = "",
    val pendingPraiseAt: Long = 0,
    /** Defaults to the legacy layout so settings saved before versioning are recognised; see [SettingsMigration]. */
    val settingsVersion: Int = SettingsMigration.LEGACY_VERSION,
) {
    val persona: Persona get() = Persona.fromId(personaId)
    val schedule: ReminderWindow get() = HydrationMath.reminderWindow(wakeMinute, bedMinute, skipWeekends)
    val effectiveIntervalMinutes: Int
        get() = if (intervalMinutes > 0) intervalMinutes else HydrationMath.autoIntervalMinutes(targetMl, cupMl, schedule)

    companion object {
        val DEFAULT_HIDDEN_APPS = setOf(
            "com.google.android.youtube",
            "com.netflix.mediaclient",
            "com.ss.android.ugc.trill",
            "com.zhiliaoapp.musically",
            "us.zoom.videomeetings",
            "com.microsoft.teams",
            "com.google.android.apps.tachyon",
        )
    }
}

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("hydra_settings", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val state = MutableStateFlow(load())

    /** True when this launch moved settings saved by v1.0 (work hours) to the wake/bed window. */
    var hasMigratedFromWorkHours = false
        private set

    val flow: StateFlow<UserSettings> get() = state
    val current: UserSettings get() = state.value

    @Synchronized
    fun update(transform: (UserSettings) -> UserSettings): UserSettings {
        val next = transform(state.value)
        prefs.edit().putString(KEY_SETTINGS, json.encodeToString(next)).apply()
        state.value = next
        return next
    }

    private fun load(): UserSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return UserSettings(settingsVersion = SettingsMigration.CURRENT_VERSION)
        val stored = try {
            json.decodeFromString<UserSettings>(raw)
        } catch (e: SerializationException) {
            Log.w(TAG, "Stored settings are unreadable, falling back to defaults: ${e.javaClass.simpleName}")
            return UserSettings(settingsVersion = SettingsMigration.CURRENT_VERSION)
        }
        if (stored.settingsVersion >= SettingsMigration.CURRENT_VERSION) return stored
        val migrated = SettingsMigration.fromWorkHours(json.parseToJsonElement(raw).jsonObject, stored)
        prefs.edit().putString(KEY_SETTINGS, json.encodeToString(migrated)).apply()
        hasMigratedFromWorkHours = stored.isOnboarded
        return migrated
    }

    private companion object {
        const val TAG = "SettingsStore"
        const val KEY_SETTINGS = "settings"
    }
}

/** Upgrades settings saved before the wake/bed window replaced work hours (v1.0). */
object SettingsMigration {
    const val LEGACY_VERSION = 0
    const val CURRENT_VERSION = 1

    // v1.0 defaulted to skipping weekends and did not store a value equal to that default.
    private const val LEGACY_SKIP_WEEKENDS_KEY = "skipWeekends"
    private const val LEGACY_SKIP_WEEKENDS_DEFAULT = true

    /** Keeps the user's weekend choice; the hours move to the new wake/bed defaults. */
    fun fromWorkHours(raw: JsonObject, stored: UserSettings): UserSettings {
        val skipWeekends = raw[LEGACY_SKIP_WEEKENDS_KEY]?.jsonPrimitive?.booleanOrNull ?: LEGACY_SKIP_WEEKENDS_DEFAULT
        return stored.copy(skipWeekends = skipWeekends, settingsVersion = CURRENT_VERSION)
    }
}
