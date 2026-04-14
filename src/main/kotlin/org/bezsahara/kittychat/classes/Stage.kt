package org.bezsahara.kittychat.classes

enum class Stage {
    Talk,
    Banned,
    AdminScope;

    override fun toString(): String {
        return name
    }

    companion object {
        fun fromString(str: String): Stage {
            return when (str) {
                "Talk" -> Talk
                "AdminScope" -> AdminScope
                "Banned" -> Banned
                else -> error("Unknown stage $str")
            }
        }
    }
}