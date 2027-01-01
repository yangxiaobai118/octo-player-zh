package app.winters.octo.i18n

import kotlinx.serialization.Serializable
import kotlin.math.abs

/**
 * The languages the apps show. A language joins only once every screen has it; until then a
 * stored choice or a phone set to it falls back to English, and no app offers a language choice.
 */
val OFFERED_LOCALES: Set<OctoLocale> = setOf(OctoLocale.En, OctoLocale.Zh)

/** Whether the apps offer a language choice at all. */
val LANGUAGE_CHOICE_OFFERED: Boolean get() = OFFERED_LOCALES.size > 1

/**
 * The entries a language picker shows: System, and each language whose locale is offered. A
 * language kept only so old backups and stored choices still read stays out of the picker.
 */
val OFFERED_LANGUAGES: List<AppLanguage> = AppLanguage.entries.filter { language ->
    when (language) {
        AppLanguage.System -> true
        AppLanguage.En -> OctoLocale.En in OFFERED_LOCALES
        AppLanguage.Ru -> OctoLocale.Ru in OFFERED_LOCALES
        AppLanguage.Zh -> OctoLocale.Zh in OFFERED_LOCALES
    }
}

// Persisted app language choice. Unknown or corrupted values degrade to System.
@Serializable
enum class AppLanguage(val code: String) {
    System("system"),
    En("en"),
    Ru("ru"),
    Zh("zh"),
    ;

    fun resolve(systemLanguageTag: String? = defaultSystemLanguageTag(), offered: Set<OctoLocale> = OFFERED_LOCALES): OctoLocale {
        val wanted = when (this) {
            System -> OctoLocale.resolve(systemLanguageTag)
            En -> OctoLocale.En
            Ru -> OctoLocale.Ru
            Zh -> OctoLocale.Zh
        }
        return if (wanted in offered) wanted else OctoLocale.En
    }

    companion object {
        fun fromCode(raw: String?): AppLanguage {
            val clean = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.code == clean } ?: System
        }

        fun defaultSystemLanguageTag(): String? = runCatching {
            java.util.Locale.getDefault()?.toLanguageTag()
        }.getOrNull()
    }
}

// Concrete UI locale backed by a canonical JSON string catalog.
enum class OctoLocale(val code: String, val nativeName: String) {
    En("en", "English"),
    Ru("ru", "Русский"),
    Zh("zh", "简体中文"),
    ;

    companion object {
        fun resolve(systemLanguageTag: String?): OctoLocale {
            val tag = systemLanguageTag?.trim()?.lowercase().orEmpty()
            if (tag == "ru" || tag.startsWith("ru-") || tag.startsWith("ru_")) {
                return Ru
            }
            if (tag == "zh" || tag.startsWith("zh-") || tag.startsWith("zh_")) {
                return Zh
            }
            return En
        }
    }
}

// CLDR cardinal plural categories used across the English, Russian and Chinese catalogs.
enum class PluralCategory(val key: String) {
    One("one"),
    Few("few"),
    Many("many"),
    Other("other"),
}

// Exact CLDR cardinal plural selection for supported locales.
// Handles Long.MIN_VALUE safely without signed-abs overflow.
fun pluralCategory(locale: OctoLocale, count: Long): PluralCategory {
    val n: ULong = if (count == Long.MIN_VALUE) Long.MAX_VALUE.toULong() + 1UL else abs(count).toULong()
    return when (locale) {
        OctoLocale.En -> if (n == 1UL) PluralCategory.One else PluralCategory.Other
        // Chinese has one form for every count.
        OctoLocale.Zh -> PluralCategory.Other
        OctoLocale.Ru -> {
            val mod10 = n % 10UL
            val mod100 = n % 100UL
            when {
                mod10 == 1UL && mod100 != 11UL -> PluralCategory.One
                mod10 in 2UL..4UL && mod100 !in 12UL..14UL -> PluralCategory.Few
                else -> PluralCategory.Many
            }
        }
    }
}

fun formatGroupedNumber(count: Long, locale: OctoLocale): String {
    val sep = if (locale == OctoLocale.Ru) '\u00A0' else ','
    val absStr = if (count == Long.MIN_VALUE) (Long.MAX_VALUE.toULong() + 1UL).toString() else abs(count).toString()
    val sb = StringBuilder(absStr.length + absStr.length / 3 + 1)
    if (count < 0L) sb.append('-')
    for (i in absStr.indices) {
        if (i > 0 && (absStr.length - i) % 3 == 0) sb.append(sep)
        sb.append(absStr[i])
    }
    return sb.toString()
}

fun pluralCategory(locale: OctoLocale, count: Int): PluralCategory = pluralCategory(locale, count.toLong())
