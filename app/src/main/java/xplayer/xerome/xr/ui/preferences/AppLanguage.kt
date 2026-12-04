package xplayer.xerome.xr.ui.preferences

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import xplayer.xerome.xr.R
import java.util.Locale

/**
 * The two languages the app ships with.
 *
 * There is no explicit "follow system" entry: until the user picks something the stored
 * locale list is empty and AppCompat resolves it against the system language. A fresh
 * install therefore opens in Chinese on a Chinese device and in English everywhere else,
 * while any later manual choice takes precedence over the system language.
 */
enum class AppLanguage(val languageTag: String, @StringRes val titleRes: Int) {
  SimplifiedChinese("zh-CN", R.string.language_simplified_chinese),
  English("en", R.string.language_english),
  ;

  companion object {
    /** True while the user has not picked a language yet, i.e. the app follows the system. */
    fun followsSystem(): Boolean = AppCompatDelegate.getApplicationLocales().isEmpty

    /** The language in effect right now, resolving the "not chosen yet" state. */
    fun current(): AppLanguage {
      val chosen = AppCompatDelegate.getApplicationLocales()
      val language = if (chosen.isEmpty) Locale.getDefault().language else chosen[0]?.language
      return if (language?.startsWith("zh") == true) SimplifiedChinese else English
    }

    /**
     * Applies [language] to the whole app. AppCompat persists the choice and re-creates the
     * running activities; on API 33+ it also hands the choice to the system's per-app
     * language API, so the entry in the system settings stays in sync.
     */
    fun apply(language: AppLanguage) {
      AppCompatDelegate.setApplicationLocales(
        LocaleListCompat.forLanguageTags(language.languageTag),
      )
    }
  }
}
