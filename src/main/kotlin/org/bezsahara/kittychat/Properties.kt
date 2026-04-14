package org.bezsahara.kittychat

import kotlinx.coroutines.SupervisorJob
import org.bezsahara.kittychat.ai.AIInstruction
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.inputStream

class Properties(propertiesFilePath: String) {
    val properties = java.util.Properties().also { p ->
        Path.of(propertiesFilePath).inputStream().use { p.load(it) }
    }

    val dataPath: Path = Path(properties.getProperty("data-path") ?: missingProp("data-path"))
    val dbPath: Path = dataPath.resolve("database.db")
    val token = properties.getProperty("open-ai-token") ?: missingProp("open-ai-token")
    val botToken = properties.getProperty("telegram-token") ?: missingProp("telegram-token")

    val aiInstruction = AIInstruction()

    val userTokenMax = 1_000_000L
    val openAiCreateTextTurnTimeoutMillis = 180_000L

    val superJob = SupervisorJob()

    private fun missingProp(name: String): Nothing {
        throw IllegalArgumentException("Property $name not found in $properties")
    }
}
