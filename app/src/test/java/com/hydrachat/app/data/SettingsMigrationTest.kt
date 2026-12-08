package com.hydrachat.app.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsMigrationTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun migrate(raw: String): UserSettings =
        SettingsMigration.fromWorkHours(json.parseToJsonElement(raw).jsonObject, json.decodeFromString(raw))

    @Test
    fun legacyDefaultKeepsSkippingWeekends() {
        val migrated = migrate("""{"isOnboarded":true,"workStartMinute":540}""")
        assertTrue(migrated.skipWeekends)
        assertEquals(SettingsMigration.CURRENT_VERSION, migrated.settingsVersion)
    }

    @Test
    fun legacyChoiceToRemindOnWeekendsIsKept() {
        assertFalse(migrate("""{"isOnboarded":true,"skipWeekends":false}""").skipWeekends)
    }

    @Test
    fun migratedSettingsAreNotMigratedAgain() {
        val encoded = json.encodeToString(UserSettings.serializer(), migrate("""{"isOnboarded":true}"""))
        val reloaded = json.decodeFromString<UserSettings>(encoded)
        assertEquals(SettingsMigration.CURRENT_VERSION, reloaded.settingsVersion)
        assertTrue(reloaded.skipWeekends)
    }
}
