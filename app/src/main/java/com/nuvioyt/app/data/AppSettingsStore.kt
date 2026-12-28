package com.nuvioyt.app.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** Exact theme palettes ported verbatim from NuvioMobile ThemeColors.kt (White is default!). */
enum class AccentPreset(
    val key: String,
    val label: String,
    val hex: Long,
    val variantHex: Long,
    val onAccentHex: Long,
    val bgHex: Long,
    val elevatedHex: Long,
    val cardHex: Long,
) {
    White("white", "White", 0xFFF5F5F5, 0xFFE0E0E0, 0xFF111111, 0xFF0D0D0D, 0xFF1A1A1A, 0xFF222222),
    Graphite("graphite", "Graphite", 0xFFAAB2BE, 0xFF687381, 0xFF111111, 0xFF0C0D0F, 0xFF17191D, 0xFF20242A),
    ArcticBlue("arctic_blue", "Arctic", 0xFF3185F5, 0xFF4D55E8, 0xFFFFFFFF, 0xFF0B0E14, 0xFF141A24, 0xFF161E2A),
    Jade("jade", "Jade", 0xFF22D37C, 0xFF0BBF9A, 0xFF111111, 0xFF0B0F0D, 0xFF141D18, 0xFF16251D),
    Gold("gold", "Gold", 0xFFE8A91C, 0xFF9A6200, 0xFF111111, 0xFF0F0E0B, 0xFF1D1A14, 0xFF262116),
    Crimson("crimson", "Crimson", 0xFFE53935, 0xFFC62828, 0xFFFFFFFF, 0xFF0D0D0D, 0xFF1A1A1A, 0xFF241A1A),
    Violet("violet", "Violet", 0xFF8E24AA, 0xFF6A1B9A, 0xFFFFFFFF, 0xFF0D0D0F, 0xFF1A1A1E, 0xFF1F1A24),
    RoseGold("rose_gold", "Rose Gold", 0xFFEC70A9, 0xFFB75AFF, 0xFF111111, 0xFF100C0F, 0xFF1F161D, 0xFF281A24);

    val color: Color get() = Color(hex)
    val variantColor: Color get() = Color(variantHex)
    val onAccentColor: Color get() = Color(onAccentHex)

    companion object {
        fun fromKey(key: String): AccentPreset = entries.firstOrNull { it.key == key } ?: White
    }
}

enum class AutoplayMode(val key: String, val label: String, val description: String) {
    ALWAYS_ON("always_on", "Both Wi-Fi and mobile data", "Autoplay feed previews on Wi-Fi and mobile data"),
    WIFI_ONLY("wifi_only", "Wi-Fi only", "Autoplay only when connected to Wi-Fi"),
    MOBILE_ONLY("mobile_only", "Mobile data only", "Autoplay only when using cellular data"),
    OFF("off", "Off", "Never autoplay videos in the Home feed");

    companion object {
        fun fromKey(key: String): AutoplayMode = entries.firstOrNull { it.key == key } ?: WIFI_ONLY
    }
}

enum class AutoplaySound(val key: String, val label: String, val description: String) {
    MUTED("muted", "Always muted", "Start inline feed previews muted"),
    SOUND_ON("sound_on", "Sound on", "Start inline feed previews with sound");

    companion object {
        fun fromKey(key: String): AutoplaySound = entries.firstOrNull { it.key == key } ?: MUTED
    }
}

object HomeTabs {
    const val FOR_YOU = "For You"
    const val TRENDING = "Trending"
    const val MUSIC = "Music"
    const val GAMING = "Gaming"
    const val PODCASTS = "Podcasts"
    const val TECH = "Tech"

    val ALL = listOf(FOR_YOU, TRENDING, MUSIC, GAMING, PODCASTS, TECH)

    fun normalize(raw: String?): String = when (raw) {
        FOR_YOU, TRENDING, MUSIC, GAMING, PODCASTS, TECH -> raw
        else -> FOR_YOU
    }
}

@Serializable
data class AppSettings(
    // Appearance (default = NuvioMobile's real White monochrome theme)
    val accentKey: String = AccentPreset.White.key,
    val amoledBlack: Boolean = true,
    val compactLibraryList: Boolean = true,
    val showChannelAvatars: Boolean = true,
    // Home & Feed
    val defaultHomeTab: String = "For You",
    val onboardingCompleted: Boolean = false,
    val preferredTopics: List<String> = emptyList(),
    val lastGreetingYear: Int = 0,
    val collapseHeaderOnScroll: Boolean = true,
    val useCookieFeed: Boolean = true,
    val useSquareMusicHero: Boolean = true,
    val skipShortsInFeed: Boolean = true,
    val autoplayModeKey: String = AutoplayMode.WIFI_ONLY.key,
    val autoplaySoundKey: String = AutoplaySound.MUTED.key,
    // Playback
    val defaultQualityHeight: Int = 1080,
    val preferH264: Boolean = true,
    val autoplayRadio: Boolean = true,
    val ambientMode: Boolean = true,
    val immersivePortraitVideo: Boolean = false,
    val showLyricsButton: Boolean = true,
    val sponsorBlockEnabled: Boolean = true,
    val sponsorBlockAutoSkip: Boolean = true,
    val defaultSpeed: Float = 1.0f,
    val doubleTapSeekSec: Int = 10,
    // Controls & Gestures
    val fullscreenSwipeGestures: Boolean = true,
    val holdTo2xSpeed: Boolean = true,
    val controlsHideMs: Long = 3500L,
    val partyDisplayName: String = "",
    // Downloads
    val saveDownloadsToPublicStorage: Boolean = false,
) {
    val preset: AccentPreset get() = AccentPreset.fromKey(accentKey)
    val autoplayMode: AutoplayMode get() = AutoplayMode.fromKey(autoplayModeKey)
    val autoplaySound: AutoplaySound get() = AutoplaySound.fromKey(autoplaySoundKey)
    val accentColor: Color get() = preset.color
    val backgroundColor: Color get() = if (amoledBlack) Color.Black else Color(preset.bgHex)
}

object AppSettingsStore {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var file: File? = null

    private val _state = MutableStateFlow(AppSettings())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    val current: AppSettings get() = _state.value

    fun init(context: Context) {
        val f = File(context.filesDir, "settings.json")
        file = f
        val loaded = runCatching {
            if (f.exists()) json.decodeFromString<AppSettings>(f.readText()) else AppSettings()
        }.getOrDefault(AppSettings())
        val normalizedTab = HomeTabs.normalize(loaded.defaultHomeTab)
        _state.value = if (normalizedTab == loaded.defaultHomeTab) loaded else loaded.copy(defaultHomeTab = normalizedTab)
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_state.value)
        _state.value = next
        val f = file ?: return
        runCatching { f.writeText(json.encodeToString(next)) }
    }

    fun resetDefaults() {
        val next = AppSettings()
        _state.value = next
        val f = file ?: return
        runCatching { f.writeText(json.encodeToString(next)) }
    }
}
