package org.bezsahara.kittychat.bot


enum class CallQ(val c: Char) {
    LangChange('a'),
    AIResponse('b')
    ;

    fun accepts(s: String?): Boolean {
        return s != null && s.length > 0 && s[0] == c
    }

    fun create(s: String): String {
        return "${c}$s"
    }
}

fun String.withoutCallQ(): String {
    return substring(1)
}