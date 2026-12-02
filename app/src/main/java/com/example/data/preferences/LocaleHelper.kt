package com.example.data.preferences

import android.content.Context
import android.content.res.Configuration
import com.example.data.model.AppLanguage
import java.util.Locale

object LocaleHelper {
    fun getLocale(language: AppLanguage): Locale {
        return when (language) {
            AppLanguage.ARABIC -> Locale("ar")
            AppLanguage.ENGLISH -> Locale.ENGLISH
        }
    }

    fun localizedContext(base: Context, language: AppLanguage): Context {
        val locale = getLocale(language)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
