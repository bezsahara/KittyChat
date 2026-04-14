package org.bezsahara.kittychat.ai

class AIInstruction {
    val default = fromResource("/ai.md")

    private fun fromResource(name: String): String {
        return this.javaClass.getResourceAsStream(name).use { stream ->
            stream!!.bufferedReader().readText()
        }
    }
}

val aiModelName = "gpt-5.4"
