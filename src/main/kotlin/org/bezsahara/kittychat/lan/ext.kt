package org.bezsahara.kittychat.lan

import org.bezsahara.jsonlan.generated.Language
import org.bezsahara.jsonlan.generated.en.LanguageEn
import org.bezsahara.jsonlan.generated.ru.LanguageRu
import org.bezsahara.jsonlan.generated.uk.LanguageUk
import org.bezsahara.kittybot.bot.updates.HandlerContext
import org.bezsahara.kittychat.bot.identityScope

val languageKey = identityScope.attrKeyOf<Language>("language")

val HandlerContext.language: Language get() = (get(languageKey) ?: error("Language not found"))

val LanEn = LanguageEn()
val LanUk = LanguageUk()
val LanRu = LanguageRu()

val allLanguages = listOf(LanEn to "en", LanUk to "uk", LanRu to "ru")

fun selectLanguage(code: String?): Language {
    return when (code) {
        null -> LanEn
        "uk" -> LanUk
        "ru" -> LanRu
        "en" -> LanEn
        else -> LanEn
    }
}