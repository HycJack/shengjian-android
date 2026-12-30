package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.BargeInSensitivity
import com.example.models.InstalledModelRecord
import com.example.models.ModelSourceType
import com.example.models.VerificationStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "shengjian_prefs")

data class AppSettings(
    val openAiBaseUrl: String = "",
    val openAiModel: String = "",
    val allowLanHttp: Boolean = false,
    val scenario: String = "日常闲聊",
    val turnGoal: String = "自然表达、温和纠错",
    val replyLanguage: String = "auto",
    val speechRate: Float = 1.0f,
    val bargeInEnabled: Boolean = true,
    val bargeInSensitivity: BargeInSensitivity = BargeInSensitivity.BALANCED,
    val bargeInWordConfirm: Boolean = true,
    val ttsMuted: Boolean = false,
    val historyEnabled: Boolean = false, // Privacy requirement: OFF by default
    val preferredModelSource: ModelSourceType = ModelSourceType.AUTO,
    val activeAsrModelId: String? = null,
    val activeTtsModelId: String? = null,
    val activeVoiceId: String? = null,
    val consentedLicenses: Set<String> = emptySet(),
    val installedModels: Map<String, InstalledModelRecord> = emptyMap()
)

class AppPreferencesRepository(private val context: Context) {
    val settingsFlow: Flow<AppSettings> = context.appDataStore.data.map { prefs ->
        AppSettings(
            openAiBaseUrl = prefs[Keys.OPENAI_BASE_URL].orEmpty(),
            openAiModel = prefs[Keys.OPENAI_MODEL].orEmpty(),
            allowLanHttp = prefs[Keys.ALLOW_LAN_HTTP] ?: false,
            scenario = prefs[Keys.SCENARIO] ?: "日常闲聊",
            turnGoal = prefs[Keys.TURN_GOAL] ?: "自然表达、温和纠错",
            replyLanguage = prefs[Keys.REPLY_LANGUAGE] ?: "auto",
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
            bargeInEnabled = prefs[Keys.BARGE_IN_ENABLED] ?: true,
            bargeInSensitivity = BargeInSensitivity.fromWire(prefs[Keys.BARGE_IN_SENSITIVITY]),
            bargeInWordConfirm = prefs[Keys.BARGE_IN_WORD_CONFIRM] ?: true,
            ttsMuted = prefs[Keys.TTS_MUTED] ?: false,
            historyEnabled = prefs[Keys.HISTORY_ENABLED] ?: false,
            preferredModelSource = ModelSourceType.fromWire(prefs[Keys.MODEL_SOURCE] ?: "auto"),
            activeAsrModelId = prefs[Keys.ACTIVE_ASR_ID],
            activeTtsModelId = prefs[Keys.ACTIVE_TTS_ID],
            activeVoiceId = prefs[Keys.ACTIVE_VOICE_ID],
            consentedLicenses = prefs[Keys.CONSENTED_LICENSES] ?: emptySet(),
            installedModels = parseInstalledModels(prefs[Keys.INSTALLED_MODELS_JSON])
        )
    }

    suspend fun updateOpenAiConfig(baseUrl: String, model: String, allowLanHttp: Boolean) {
        context.appDataStore.edit {
            it[Keys.OPENAI_BASE_URL] = baseUrl.trim()
            it[Keys.OPENAI_MODEL] = model.trim()
            it[Keys.ALLOW_LAN_HTTP] = allowLanHttp
        }
    }

    suspend fun updateCoachConfig(scenario: String, goal: String, replyLanguage: String) {
        context.appDataStore.edit {
            it[Keys.SCENARIO] = scenario
            it[Keys.TURN_GOAL] = goal
            it[Keys.REPLY_LANGUAGE] = replyLanguage
        }
    }

    suspend fun updateSpeechRate(rate: Float) {
        context.appDataStore.edit {
            it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.4f)
        }
    }

    suspend fun updateBargeIn(enabled: Boolean, sensitivity: BargeInSensitivity, wordConfirm: Boolean) {
        context.appDataStore.edit {
            it[Keys.BARGE_IN_ENABLED] = enabled
            it[Keys.BARGE_IN_SENSITIVITY] = sensitivity.name
            it[Keys.BARGE_IN_WORD_CONFIRM] = wordConfirm
        }
    }

    suspend fun updateMuted(muted: Boolean) {
        context.appDataStore.edit { it[Keys.TTS_MUTED] = muted }
    }

    suspend fun updateHistoryEnabled(enabled: Boolean) {
        context.appDataStore.edit { it[Keys.HISTORY_ENABLED] = enabled }
    }

    suspend fun updatePreferredSource(source: ModelSourceType) {
        context.appDataStore.edit { it[Keys.MODEL_SOURCE] = source.wireName }
    }

    suspend fun updateActiveModels(asrId: String?, ttsId: String?, voiceId: String?) {
        context.appDataStore.edit {
            if (asrId == null) it.remove(Keys.ACTIVE_ASR_ID) else it[Keys.ACTIVE_ASR_ID] = asrId
            if (ttsId == null) it.remove(Keys.ACTIVE_TTS_ID) else it[Keys.ACTIVE_TTS_ID] = ttsId
            if (voiceId == null) it.remove(Keys.ACTIVE_VOICE_ID) else it[Keys.ACTIVE_VOICE_ID] = voiceId
        }
    }

    suspend fun recordLicenseConsent(modelId: String) {
        context.appDataStore.edit {
            val current = it[Keys.CONSENTED_LICENSES] ?: emptySet()
            it[Keys.CONSENTED_LICENSES] = current + modelId
        }
    }

    suspend fun upsertInstalledModel(record: InstalledModelRecord) {
        context.appDataStore.edit { prefs ->
            val current = parseInstalledModels(prefs[Keys.INSTALLED_MODELS_JSON]).toMutableMap()
            current[record.modelId] = record
            prefs[Keys.INSTALLED_MODELS_JSON] = serializeInstalledModels(current)
        }
    }

    suspend fun removeInstalledModel(modelId: String) {
        context.appDataStore.edit { prefs ->
            val current = parseInstalledModels(prefs[Keys.INSTALLED_MODELS_JSON]).toMutableMap()
            current.remove(modelId)
            prefs[Keys.INSTALLED_MODELS_JSON] = serializeInstalledModels(current)
            if (prefs[Keys.ACTIVE_ASR_ID] == modelId) prefs.remove(Keys.ACTIVE_ASR_ID)
            if (prefs[Keys.ACTIVE_TTS_ID] == modelId) prefs.remove(Keys.ACTIVE_TTS_ID)
        }
    }

    private fun serializeInstalledModels(map: Map<String, InstalledModelRecord>): String {
        val arr = JSONArray()
        map.values.forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("modelId", rec.modelId)
                    put("localDirPath", rec.localDirPath)
                    put("installedSource", rec.installedSource)
                    put("installedRevision", rec.installedRevision)
                    put("installedAtEpochMs", rec.installedAtEpochMs)
                    put("totalBytes", rec.totalBytes)
                    put("enabled", rec.enabled)
                    put("verificationStatus", rec.verificationStatus.name)
                    put("verificationNote", rec.verificationNote)
                    put("verifiedLanguages", JSONArray(rec.verifiedLanguages))
                    put("verifiedVoices", JSONArray(rec.verifiedVoices))
                    put("runtimeVerified", rec.runtimeVerified)
                }
            )
        }
        return arr.toString()
    }

    private fun parseInstalledModels(raw: String?): Map<String, InstalledModelRecord> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            buildMap {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.getString("modelId")
                    put(
                        id,
                        InstalledModelRecord(
                            modelId = id,
                            localDirPath = obj.getString("localDirPath"),
                            installedSource = obj.optString("installedSource", "local"),
                            installedRevision = obj.optString("installedRevision", ""),
                            installedAtEpochMs = obj.optLong("installedAtEpochMs", 0L),
                            totalBytes = obj.optLong("totalBytes", 0L),
                            enabled = obj.optBoolean("enabled", true),
                            verificationStatus = VerificationStatus.entries.firstOrNull {
                                it.name == obj.optString("verificationStatus")
                            } ?: VerificationStatus.UNVERIFIED,
                            verificationNote = obj.optString("verificationNote", ""),
                            verifiedLanguages = obj.optJSONArray("verifiedLanguages").toStrings(),
                            verifiedVoices = obj.optJSONArray("verifiedVoices").toStrings(),
                            runtimeVerified = obj.optBoolean("runtimeVerified", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun JSONArray?.toStrings(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) add(optString(i))
        }.filter { it.isNotBlank() }
    }

    private object Keys {
        val OPENAI_BASE_URL = stringPreferencesKey("openai_base_url")
        val OPENAI_MODEL = stringPreferencesKey("openai_model")
        val ALLOW_LAN_HTTP = booleanPreferencesKey("allow_lan_http")
        val SCENARIO = stringPreferencesKey("scenario")
        val TURN_GOAL = stringPreferencesKey("turn_goal")
        val REPLY_LANGUAGE = stringPreferencesKey("reply_language")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val BARGE_IN_ENABLED = booleanPreferencesKey("barge_in_enabled")
        val BARGE_IN_SENSITIVITY = stringPreferencesKey("barge_in_sensitivity")
        val BARGE_IN_WORD_CONFIRM = booleanPreferencesKey("barge_in_word_confirm")
        val TTS_MUTED = booleanPreferencesKey("tts_muted")
        val HISTORY_ENABLED = booleanPreferencesKey("history_enabled")
        val MODEL_SOURCE = stringPreferencesKey("model_source")
        val ACTIVE_ASR_ID = stringPreferencesKey("active_asr_id")
        val ACTIVE_TTS_ID = stringPreferencesKey("active_tts_id")
        val ACTIVE_VOICE_ID = stringPreferencesKey("active_voice_id")
        val CONSENTED_LICENSES = stringSetPreferencesKey("consented_licenses")
        val INSTALLED_MODELS_JSON = stringPreferencesKey("installed_models_json")
    }
}
