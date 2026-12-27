package io.github.opensourceit.bhagavadgita.core.common

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LanguageManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val draftPrefs: SharedPreferences = context.getSharedPreferences("note_drafts", Context.MODE_PRIVATE)

    private val _currentLanguage = MutableStateFlow(getSelectedLanguage())
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    private val _themeMode = MutableStateFlow(getThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _navbarStyle = MutableStateFlow(getNavbarStyle())
    val navbarStyle: StateFlow<NavbarStyle> = _navbarStyle.asStateFlow()

    private val _shlokOfDayMode = MutableStateFlow(getShlokOfDayMode())
    val shlokOfDayMode: StateFlow<ShlokOfDayMode> = _shlokOfDayMode.asStateFlow()

    private val _verseMasteryMap = MutableStateFlow(loadVerseMasteryMap())
    val verseMasteryMap: StateFlow<Map<String, Int>> = _verseMasteryMap.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(_themeMode.value.isDark)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _dynamicColor = MutableStateFlow(isDynamicColorEnabled())
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    private val _devanagariFont = MutableStateFlow(getDevanagariFont())
    val devanagariFont: StateFlow<DevanagariFontOption> = _devanagariFont.asStateFlow()

    private val _englishFont = MutableStateFlow(getEnglishFont())
    val englishFont: StateFlow<EnglishFontOption> = _englishFont.asStateFlow()

    private val _customDevFontInfo = MutableStateFlow(getCustomFontInfo(CustomFontSlot.DEVANAGARI))
    val customDevFontInfo: StateFlow<CustomFontInfo?> = _customDevFontInfo.asStateFlow()

    private val _customEnFontInfo = MutableStateFlow(getCustomFontInfo(CustomFontSlot.ENGLISH))
    val customEnFontInfo: StateFlow<CustomFontInfo?> = _customEnFontInfo.asStateFlow()

    private val _customDevFonts = MutableStateFlow(getCustomFonts(CustomFontSlot.DEVANAGARI))
    val customDevFonts: StateFlow<List<CustomFontInfo>> = _customDevFonts.asStateFlow()

    private val _customEnFonts = MutableStateFlow(getCustomFonts(CustomFontSlot.ENGLISH))
    val customEnFonts: StateFlow<List<CustomFontInfo>> = _customEnFonts.asStateFlow()

    private val _boldShlok = MutableStateFlow(isBoldShlokEnabled())
    val boldShlok: StateFlow<Boolean> = _boldShlok.asStateFlow()

    private val _showSynonyms = MutableStateFlow(isShowSynonymsEnabled())
    val showSynonyms: StateFlow<Boolean> = _showSynonyms.asStateFlow()

    private val _baseFontSize = MutableStateFlow(getFontSize())
    val baseFontSize: StateFlow<Float> = _baseFontSize.asStateFlow()

    private val _appFontScale = MutableStateFlow(getAppFontScale())
    val appFontScale: StateFlow<Float> = _appFontScale.asStateFlow()

    private val _purportSmartSearchEnabled = MutableStateFlow(isPurportSmartSearchEnabled())
    val purportSmartSearchEnabled: StateFlow<Boolean> = _purportSmartSearchEnabled.asStateFlow()

    private val _coreSmartSearchEnabled = MutableStateFlow(isCoreSmartSearchEnabled())
    val coreSmartSearchEnabled: StateFlow<Boolean> = _coreSmartSearchEnabled.asStateFlow()

    private val _hideShlok = MutableStateFlow(isSectionHidden("hide_shlok"))
    val hideShlok: StateFlow<Boolean> = _hideShlok.asStateFlow()

    private val _hideTransliteration = MutableStateFlow(isSectionHidden("hide_transliteration"))
    val hideTransliteration: StateFlow<Boolean> = _hideTransliteration.asStateFlow()

    private val _hideSynonyms = MutableStateFlow(isSectionHidden("hide_synonyms"))
    val hideSynonyms: StateFlow<Boolean> = _hideSynonyms.asStateFlow()

    private val _hideTranslation = MutableStateFlow(isSectionHidden("hide_translation"))
    val hideTranslation: StateFlow<Boolean> = _hideTranslation.asStateFlow()

    private val _hidePurport = MutableStateFlow(isSectionHidden("hide_purport"))
    val hidePurport: StateFlow<Boolean> = _hidePurport.asStateFlow()

    private val _purportSmartSearchPromptShown = MutableStateFlow(isPurportSmartSearchPromptShown())
    val purportSmartSearchPromptShown: StateFlow<Boolean> = _purportSmartSearchPromptShown.asStateFlow()

    fun getSelectedLanguage(): String {
        return prefs.getString("language", AppLanguage.HINDI.code) ?: AppLanguage.HINDI.code
    }

    fun setLanguage(lang: String) {
        prefs.edit().putString("language", lang).apply()
        _currentLanguage.value = lang
    }

    fun getThemePreference(): Boolean = getThemeMode().isDark

    fun setThemePreference(isDark: Boolean) {
        setThemeMode(if (isDark) AppThemeMode.DARK else AppThemeMode.LIGHT)
    }

    fun getThemeMode(): AppThemeMode {
        val legacyDark = prefs.getBoolean("is_dark_theme", false)
        return AppThemeMode.fromCode(prefs.getString("theme_mode", null), legacyDark)
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit()
            .putString("theme_mode", mode.code)
            .putBoolean("is_dark_theme", mode.isDark)
            .apply()
        _themeMode.value = mode
        _isDarkTheme.value = mode.isDark
    }

    fun isDynamicColorEnabled(): Boolean = prefs.getBoolean("dynamic_color", false)

    fun setDynamicColorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("dynamic_color", enabled).apply()
        _dynamicColor.value = enabled
    }

    fun getDevanagariFont(): DevanagariFontOption =
        DevanagariFontOption.fromCode(prefs.getString("devanagari_font", null))

    fun setDevanagariFont(option: DevanagariFontOption) {
        prefs.edit().putString("devanagari_font", option.code).apply()
        _devanagariFont.value = option
    }

    fun getEnglishFont(): EnglishFontOption =
        EnglishFontOption.fromCode(prefs.getString("english_font", null))

    fun setEnglishFont(option: EnglishFontOption) {
        prefs.edit().putString("english_font", option.code).apply()
        _englishFont.value = option
    }

    fun isBoldShlokEnabled(): Boolean = prefs.getBoolean("bold_shlok", true)

    fun setBoldShlokEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("bold_shlok", enabled).apply()
        _boldShlok.value = enabled
    }

    fun isShowSynonymsEnabled(): Boolean = prefs.getBoolean("show_synonyms", true)

    fun setShowSynonymsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("show_synonyms", enabled).apply()
        _showSynonyms.value = enabled
    }

    fun getCustomFontInfo(slot: CustomFontSlot): CustomFontInfo? {
        val path = prefs.getString("custom_font_path_${slot.key}", null) ?: return null
        val name = prefs.getString("custom_font_name_${slot.key}", null) ?: return null
        if (CustomFontManager.loadFontFamily(path) == null) return null
        return CustomFontInfo(path = path, displayName = name)
    }

    fun getCustomFonts(slot: CustomFontSlot): List<CustomFontInfo> {
        val raw = prefs.getString("custom_font_list_${slot.key}", null)
        val list = if (!raw.isNullOrBlank()) {
            raw.split("\n").mapNotNull { line ->
                val parts = line.split("\t", limit = 2)
                if (parts.size == 2 && CustomFontManager.loadFontFamily(parts[0]) != null) {
                    CustomFontInfo(path = parts[0], displayName = parts[1])
                } else null
            }
        } else emptyList()
        if (list.isNotEmpty()) return list
        // Backward compatibility: migrate legacy single custom font into the list!
        val legacy = getCustomFontInfo(slot) ?: return emptyList()
        saveCustomFontList(slot, listOf(legacy))
        return listOf(legacy)
    }

    private fun saveCustomFontList(slot: CustomFontSlot, fonts: List<CustomFontInfo>) {
        val encoded = fonts.joinToString("\n") { "${it.path}\t${it.displayName}" }
        prefs.edit().putString("custom_font_list_${slot.key}", encoded).apply()
    }

    fun selectCustomFont(info: CustomFontInfo, slot: CustomFontSlot) {
        prefs.edit()
            .putString("custom_font_path_${slot.key}", info.path)
            .putString("custom_font_name_${slot.key}", info.displayName)
            .apply()
        when (slot) {
            CustomFontSlot.DEVANAGARI -> {
                _customDevFontInfo.value = info
                setDevanagariFont(DevanagariFontOption.CUSTOM)
            }
            CustomFontSlot.ENGLISH -> {
                _customEnFontInfo.value = info
                setEnglishFont(EnglishFontOption.CUSTOM)
            }
        }
    }

    fun removeCustomFont(info: CustomFontInfo, slot: CustomFontSlot) {
        CustomFontManager.removeFontFile(info.path)
        val updated = getCustomFonts(slot).filterNot { it.path == info.path }
        saveCustomFontList(slot, updated)
        val active = getCustomFontInfo(slot)
        if (active?.path == info.path) {
            val fallback = updated.lastOrNull()
            if (fallback != null) {
                selectCustomFont(fallback, slot)
            } else {
                prefs.edit()
                    .remove("custom_font_path_${slot.key}")
                    .remove("custom_font_name_${slot.key}")
                    .apply()
                when (slot) {
                    CustomFontSlot.DEVANAGARI -> {
                        _customDevFontInfo.value = null
                        if (_devanagariFont.value == DevanagariFontOption.CUSTOM) {
                            setDevanagariFont(DevanagariFontOption.NOTO_SANS)
                        }
                    }
                    CustomFontSlot.ENGLISH -> {
                        _customEnFontInfo.value = null
                        if (_englishFont.value == EnglishFontOption.CUSTOM) {
                            setEnglishFont(EnglishFontOption.INTER)
                        }
                    }
                }
            }
        }
        when (slot) {
            CustomFontSlot.DEVANAGARI -> _customDevFonts.value = updated
            CustomFontSlot.ENGLISH -> _customEnFonts.value = updated
        }
    }

    fun importCustomFont(uri: Uri, slot: CustomFontSlot): Result<CustomFontInfo> {
        val result = CustomFontManager.importFont(context, uri, slot)
        result.onSuccess { info ->
            val updated = getCustomFonts(slot) + info
            saveCustomFontList(slot, updated)
            when (slot) {
                CustomFontSlot.DEVANAGARI -> _customDevFonts.value = updated
                CustomFontSlot.ENGLISH -> _customEnFonts.value = updated
            }
            selectCustomFont(info, slot)
        }
        return result
    }

    fun clearCustomFont(slot: CustomFontSlot) {
        CustomFontManager.clearCustomFont(context, slot)
        prefs.edit()
            .remove("custom_font_path_${slot.key}")
            .remove("custom_font_name_${slot.key}")
            .remove("custom_font_list_${slot.key}")
            .apply()
        when (slot) {
            CustomFontSlot.DEVANAGARI -> {
                _customDevFontInfo.value = null
                _customDevFonts.value = emptyList()
                if (_devanagariFont.value == DevanagariFontOption.CUSTOM) {
                    setDevanagariFont(DevanagariFontOption.NOTO_SANS)
                }
            }
            CustomFontSlot.ENGLISH -> {
                _customEnFontInfo.value = null
                _customEnFonts.value = emptyList()
                if (_englishFont.value == EnglishFontOption.CUSTOM) {
                    setEnglishFont(EnglishFontOption.INTER)
                }
            }
        }
    }

    fun getFontSize(): Float {
        return prefs.getFloat("base_font_size", 12f).coerceIn(8f, 45f)
    }

    fun setFontSize(size: Float) {
        val clamped = size.coerceIn(8f, 45f)
        prefs.edit().putFloat("base_font_size", clamped).apply()
        _baseFontSize.value = clamped
    }

    fun getAppFontScale(): Float {
        return prefs.getFloat("app_font_scale", 1.0f).coerceIn(0.80f, 1.30f)
    }

    fun setAppFontScale(scale: Float) {
        val clamped = scale.coerceIn(0.80f, 1.30f)
        prefs.edit().putFloat("app_font_scale", clamped).apply()
        _appFontScale.value = clamped
    }

    fun isOnboardingCompleted(): Boolean {
        return prefs.getBoolean("onboarding_completed", false)
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean("onboarding_completed", completed).apply()
    }

    fun saveLastRead(chapterId: Int, verseNumber: Int) {
        prefs.edit().putInt("last_chapter", chapterId).putInt("last_verse", verseNumber).apply()
    }

    fun getNoteDraft(chapterId: Int, verseNumber: Int): Pair<String, String>? {
        val key = "${chapterId}_${verseNumber}"
        val content = draftPrefs.getString("c_$key", null) ?: return null
        val tags = draftPrefs.getString("t_$key", "") ?: ""
        return content to tags
    }

    fun saveNoteDraft(chapterId: Int, verseNumber: Int, content: String, tags: String) {
        val key = "${chapterId}_${verseNumber}"
        if (content.isBlank() && tags.isBlank()) {
            clearNoteDraft(chapterId, verseNumber)
        } else {
            draftPrefs.edit()
                .putString("c_$key", content)
                .putString("t_$key", tags)
                .apply()
        }
    }

    fun clearNoteDraft(chapterId: Int, verseNumber: Int) {
        val key = "${chapterId}_${verseNumber}"
        draftPrefs.edit()
            .remove("c_$key")
            .remove("t_$key")
            .apply()
    }

    fun getLastReadChapter(): Int = prefs.getInt("last_chapter", 1)
    fun getLastReadVerse(): Int = prefs.getInt("last_verse", 1)

    fun saveLastScreen(route: String) {
        prefs.edit().putString("last_screen_route", route).apply()
    }

    fun getLastScreen(): String? = prefs.getString("last_screen_route", null)

    fun saveLastMainTab(pageIndex: Int) {
        prefs.edit().putInt("last_main_tab", pageIndex).apply()
    }

    fun getLastMainTab(): Int = prefs.getInt("last_main_tab", 0)

    fun isTopBarTutorialCompleted(): Boolean {
        return prefs.getBoolean("topbar_tutorial_completed", false)
    }

    fun setTopBarTutorialCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean("topbar_tutorial_completed", completed).apply()
    }

    fun isReaderTutorialCompleted(): Boolean {
        return prefs.getBoolean("reader_tutorial_completed", false)
    }

    fun setReaderTutorialCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean("reader_tutorial_completed", completed).apply()
    }

    fun isReaderSwipeTutorialCompleted(): Boolean {
        return prefs.getBoolean("reader_swipe_tutorial_completed", false)
    }

    fun setReaderSwipeTutorialCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean("reader_swipe_tutorial_completed", completed).apply()
    }

    fun isSelectionTutorialCompleted(): Boolean {
        return prefs.getBoolean("selection_tutorial_completed", false)
    }

    fun setSelectionTutorialCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean("selection_tutorial_completed", completed).apply()
    }

    fun isStudyHubTutorialCompleted(): Boolean {
        return prefs.getBoolean("study_hub_tutorial_completed", false)
    }

    fun setStudyHubTutorialCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean("study_hub_tutorial_completed", completed).apply()
    }

    fun isHomeTutorialCompleted(): Boolean {
        return prefs.getBoolean("home_tutorial_completed", false)
    }

    fun setHomeTutorialCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean("home_tutorial_completed", completed).apply()
    }

    fun isReaderNoteTutorialCompleted(): Boolean {
        return prefs.getBoolean("reader_note_tutorial_completed", false)
    }

    fun setReaderNoteTutorialCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean("reader_note_tutorial_completed", completed).apply()
    }

    fun isReaderChapterPillTutorialCompleted(): Boolean {
        return prefs.getBoolean("reader_chapter_pill_tutorial_completed", false)
    }

    fun setReaderChapterPillTutorialCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean("reader_chapter_pill_tutorial_completed", completed).apply()
    }

    fun isReaderProfileTutorialCompleted(): Boolean {
        return prefs.getBoolean("reader_profile_tutorial_completed", false)
    }

    fun setReaderProfileTutorialCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean("reader_profile_tutorial_completed", completed).apply()
    }

    fun isNavbarStyleTutorialCompleted(): Boolean {
        return prefs.getBoolean("navbar_style_tutorial_completed", false)
    }

    fun setNavbarStyleTutorialCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean("navbar_style_tutorial_completed", completed).apply()
    }

    fun isPurportSmartSearchEnabled(): Boolean {
        return prefs.getBoolean("purport_smart_search_enabled", false)
    }

    fun setPurportSmartSearchEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("purport_smart_search_enabled", enabled).apply()
        _purportSmartSearchEnabled.value = enabled
    }

    fun isPurportSmartSearchPromptShown(): Boolean {
        return prefs.getBoolean("purport_smart_search_prompt_shown", false)
    }

    fun setPurportSmartSearchPromptShown(shown: Boolean = true) {
        prefs.edit().putBoolean("purport_smart_search_prompt_shown", shown).apply()
        _purportSmartSearchPromptShown.value = shown
    }

    fun isCoreSmartSearchEnabled(): Boolean {
        return prefs.getBoolean("core_smart_search_enabled", true)
    }

    fun setCoreSmartSearchEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("core_smart_search_enabled", enabled).apply()
        _coreSmartSearchEnabled.value = enabled
    }

    private fun isSectionHidden(key: String): Boolean = prefs.getBoolean(key, false)

    fun setHideShlok(hidden: Boolean) {
        prefs.edit().putBoolean("hide_shlok", hidden).apply()
        _hideShlok.value = hidden
    }

    fun setHideTransliteration(hidden: Boolean) {
        prefs.edit().putBoolean("hide_transliteration", hidden).apply()
        _hideTransliteration.value = hidden
    }

    fun setHideSynonyms(hidden: Boolean) {
        prefs.edit().putBoolean("hide_synonyms", hidden).apply()
        _hideSynonyms.value = hidden
    }

    fun setHideTranslation(hidden: Boolean) {
        prefs.edit().putBoolean("hide_translation", hidden).apply()
        _hideTranslation.value = hidden
    }

    fun setHidePurport(hidden: Boolean) {
        prefs.edit().putBoolean("hide_purport", hidden).apply()
        _hidePurport.value = hidden
    }

    fun getRecentSearches(): List<String> {
        val raw = prefs.getString("recent_searches", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("\u001F").filter { it.isNotBlank() }
    }

    fun addRecentSearch(query: String, maxItems: Int = 6) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        val updated = buildList {
            add(trimmed)
            getRecentSearches().forEach { existing ->
                if (!existing.equals(trimmed, ignoreCase = true) && size < maxItems) {
                    add(existing)
                }
            }
        }
        prefs.edit().putString("recent_searches", updated.joinToString("\u001F")).apply()
    }

    fun clearRecentSearches() {
        prefs.edit().remove("recent_searches").apply()
    }

    fun getNavbarStyle(): NavbarStyle {
        return NavbarStyle.fromCode(prefs.getString("navbar_style", null))
    }

    fun setNavbarStyle(style: NavbarStyle) {
        prefs.edit().putString("navbar_style", style.code).apply()
        _navbarStyle.value = style
    }

    fun getShlokOfDayMode(): ShlokOfDayMode {
        return ShlokOfDayMode.fromCode(prefs.getString("shlok_of_day_mode", null))
    }

    fun setShlokOfDayMode(mode: ShlokOfDayMode) {
        prefs.edit().putString("shlok_of_day_mode", mode.code).apply()
        _shlokOfDayMode.value = mode
    }

    private fun todayDateKey(): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        return sdf.format(java.util.Date())
    }

    /**
     * Returns today's Golden Shlok reference using a persisted no-repeat shuffle bag.
     * Advances by 1 slot each calendar day; reshuffles only after every entry has been shown.
     */
    fun getTodayGoldenVerseRef(): Pair<Int, Int> {
        val entries = EssentialVerses.ENTRIES
        val size = entries.size
        val today = todayDateKey()

        var bag = prefs.getString("golden_bag_order", null)
            ?.split(',')
            ?.mapNotNull { it.toIntOrNull() }
            ?.filter { it in 0 until size }
            ?.distinct()
            ?.takeIf { it.size == size }
            ?: (0 until size).shuffled()

        var idx = prefs.getInt("golden_bag_index", 0)
        val lastDay = prefs.getString("golden_bag_last_day", null)

        if (lastDay == null) {
            idx = 0
            prefs.edit()
                .putString("golden_bag_order", bag.joinToString(","))
                .putInt("golden_bag_index", idx)
                .putString("golden_bag_last_day", today)
                .apply()
        } else if (lastDay != today) {
            idx += 1
            if (idx >= size) {
                bag = (0 until size).shuffled()
                idx = 0
            }
            prefs.edit()
                .putString("golden_bag_order", bag.joinToString(","))
                .putInt("golden_bag_index", idx)
                .putString("golden_bag_last_day", today)
                .apply()
        } else if (idx !in 0 until size) {
            idx = 0
        }

        val entry = entries[bag[idx]]
        return entry.chapterId to entry.verseNumber
    }

    fun getCachedAll700VerseRefForToday(): Pair<Int, Int>? {
        val today = todayDateKey()
        if (prefs.getString("all700_last_day", null) != today) return null
        val ch = prefs.getInt("all700_chapter_id", -1)
        val v = prefs.getInt("all700_verse_number", -1)
        return if (ch in 1..18 && v > 0) ch to v else null
    }

    fun cacheAll700VerseRefForToday(chapterId: Int, verseNumber: Int) {
        prefs.edit()
            .putString("all700_last_day", todayDateKey())
            .putInt("all700_chapter_id", chapterId)
            .putInt("all700_verse_number", verseNumber)
            .apply()
    }

    private fun loadVerseMasteryMap(): Map<String, Int> {
        val raw = prefs.getString("verse_mastery_map", null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, Int>()
        raw.split('|').forEach { pair ->
            val parts = pair.split(':')
            if (parts.size == 2) {
                val status = parts[1].toIntOrNull()
                if (status != null && status > 0) {
                    result[parts[0]] = status
                }
            }
        }
        return result
    }

    private fun persistVerseMasteryMap(map: Map<String, Int>) {
        val encoded = map.entries
            .filter { it.value > 0 }
            .joinToString("|") { "${it.key}:${it.value}" }
        prefs.edit().putString("verse_mastery_map", encoded).apply()
        _verseMasteryMap.value = map
    }

    /**
     * SSOT mastery setter for any verse (independent of Bookmarks — never creates a bookmark).
     */
    fun setVerseMastery(chapterId: Int, verseNumber: Int, status: Int) {
        val key = EssentialVerses.canonicalKey(chapterId, verseNumber)
        val updated = _verseMasteryMap.value.toMutableMap()
        if (status <= 0) {
            updated.remove(key)
        } else {
            updated[key] = status.coerceIn(1, 2)
        }
        persistVerseMasteryMap(updated)
    }

    /**
     * One-way non-destructive hydration from existing bookmarked verses so prior
     * Learning / Mastered progress carries straight into the SSOT map.
     */
    fun hydrateMissingVerseMastery(entries: Map<String, Int>) {
        if (entries.isEmpty()) return
        val current = _verseMasteryMap.value
        var changed = false
        val updated = current.toMutableMap()
        entries.forEach { (key, status) ->
            if (status > 0 && !updated.containsKey(key)) {
                updated[key] = status.coerceIn(1, 2)
                changed = true
            }
        }
        if (changed) persistVerseMasteryMap(updated)
    }
}
