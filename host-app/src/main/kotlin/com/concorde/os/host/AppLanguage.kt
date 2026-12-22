package com.concorde.os.host

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

/** Language of the ConcordeOS Host interface. */
enum class AppLanguage { System, Chinese, English }

/** The app language lives in SharedPreferences so an Activity can read it before it is created. */
object AppLanguageStore {
    private const val PREFS = "app-language"
    private const val KEY = "language"

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext ?: context
    }

    fun get(context: Context): AppLanguage {
        val value = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return runCatching { AppLanguage.valueOf(value.orEmpty()) }.getOrDefault(AppLanguage.System)
    }

    fun set(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, language.name).apply()
    }

    /** The concrete language in use: System resolves against the phone's language. */
    fun effective(context: Context): AppLanguage {
        val chosen = get(context)
        if (chosen != AppLanguage.System) return chosen
        return if (Resources.getSystem().configuration.locales[0].language.startsWith("zh")) {
            AppLanguage.Chinese
        } else {
            AppLanguage.English
        }
    }

    /** A context whose resources use the chosen language. */
    fun wrap(context: Context): Context {
        val locale = when (get(context)) {
            AppLanguage.System -> return context
            AppLanguage.Chinese -> Locale.SIMPLIFIED_CHINESE
            AppLanguage.English -> Locale.ENGLISH
        }
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        return context.createConfigurationContext(configuration)
    }

    /** Whether the interface is currently showing Chinese text. */
    fun isChinese(context: Context? = null): Boolean {
        val ctx = context ?: appContext ?: return false
        return effective(ctx) == AppLanguage.Chinese
    }
}

/** Picks the Chinese text when the app language resolves to Chinese, the English text otherwise. */
fun loc(en: String, zh: String): String = if (AppLanguageStore.isChinese()) zh else en
