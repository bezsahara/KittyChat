package org.bezsahara.kittychat.db

import org.bezsahara.kittychat.classes.Permission
import org.bezsahara.kittychat.classes.Stage
import org.bezsahara.kittychat.classes.User
import org.bezsahara.kittybot.telegram.classes.chat.ChatId
import java.sql.ResultSet
import java.sql.SQLException

class UserDB {

    context(db: Database)
    fun setup(): UserDB {
        db.conn.createStatement().use { statement ->
            statement.execute(
                """
                CREATE TABLE IF NOT EXISTS users (
                    chat_id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    permission TEXT NOT NULL,
                    stage TEXT NOT NULL DEFAULT '',
                    stageSaved TEXT NOT NULL DEFAULT '',
                    language TEXT NOT NULL DEFAULT '',
                    tokens INTEGER NOT NULL DEFAULT 0,
                    max_tokens INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
        }
        ensureColumnExists("stage TEXT NOT NULL DEFAULT ''")
        ensureColumnExists("stageSaved TEXT NOT NULL DEFAULT ''")
        ensureColumnExists("language TEXT NOT NULL DEFAULT ''")
        ensureColumnExists("tokens INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists("max_tokens INTEGER NOT NULL DEFAULT 0")
        return this
    }

    context(db: Database)
    fun create(user: User) {
        db.conn.prepareStatement(
            """
            INSERT INTO users (chat_id, name, permission, stage, stageSaved, language, tokens, max_tokens)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, user.chatId.value)
            statement.setString(2, user.name)
            statement.setString(3, user.permission.toDBString())
            statement.setString(4, user.stage.toString())
            statement.setString(5, user.stageSaved)
            statement.setString(6, user.language)
            statement.setLong(7, user.tokens)
            statement.setLong(8, user.maxTokens)
            statement.executeUpdate()
        }
    }

    context(db: Database)
    fun exists(chatId: ChatId): Boolean {
        db.conn.prepareStatement(
            """
            SELECT 1
            FROM users
            WHERE chat_id = ?
            LIMIT 1
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, chatId.value)
            statement.executeQuery().use { resultSet ->
                return resultSet.next()
            }
        }
    }

    context(db: Database)
    fun listAll(): List<User> {
        db.conn.prepareStatement(
            """
            SELECT chat_id, name, permission, stage, stageSaved, language, tokens, max_tokens
            FROM users
            """.trimIndent()
        ).use { statement ->
            statement.executeQuery().use { resultSet ->
                val users = mutableListOf<User>()

                while (resultSet.next()) {
                    users += resultSet.toUser()
                }

                return users
            }
        }
    }

    context(db: Database)
    fun get(chatId: ChatId): User? {
        db.conn.prepareStatement(
            """
            SELECT chat_id, name, permission, stage, stageSaved, language, tokens, max_tokens
            FROM users
            WHERE chat_id = ?
            LIMIT 1
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, chatId.value)
            statement.executeQuery().use { resultSet ->
                return if (resultSet.next()) resultSet.toUser() else null
            }
        }
    }

    context(db: Database)
    fun delete(chatId: ChatId) {
        db.conn.prepareStatement(
            """
            DELETE FROM users
            WHERE chat_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, chatId.value)
            statement.executeUpdate()
        }
    }

    context(db: Database)
    fun updateStage(chatId: ChatId, stage: Stage, stageSaved: String) {
        db.conn.prepareStatement(
            """
            UPDATE users
            SET stage = ?, stageSaved = ?
            WHERE chat_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, stage.toString())
            statement.setString(2, stageSaved)
            statement.setString(3, chatId.value)
            statement.executeUpdate()
        }
    }

    private val allowedLangs = hashSetOf("uk", "ru", "en")

    context(db: Database)
    fun updateLanguage(chatId: ChatId, language: String) {
        require(allowedLangs.contains(language)) { "Language $language is not allowed" }
        db.conn.prepareStatement(
            """
            UPDATE users
            SET language = ?
            WHERE chat_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, language)
            statement.setString(2, chatId.value)
            statement.executeUpdate()
        }
    }

    context(db: Database)
    fun updateTokens(user: User, newTokens: Long) {
        require(newTokens <= user.maxTokens) { "Tokens cannot be more than max tokens ${user.maxTokens}" }

        db.conn.prepareStatement(
            """
            UPDATE users
            SET tokens = ?
            WHERE chat_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setLong(1, newTokens)
            statement.setString(2, user.chatId.value)
            statement.executeUpdate()
        }
    }

    context(db: Database)
    fun updateMaxToken(chatId: ChatId, newMaxTokens: Long) {
        val user = get(chatId) ?: error("User ${chatId.value} not found")
        require(newMaxTokens >= 0) { "Max tokens cannot be less than zero" }
        require(newMaxTokens >= user.tokens) { "Max tokens cannot be less than current tokens ${user.tokens}" }

        db.conn.prepareStatement(
            """
            UPDATE users
            SET max_tokens = ?
            WHERE chat_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setLong(1, newMaxTokens)
            statement.setString(2, chatId.value)
            statement.executeUpdate()
        }
    }

    context(db: Database)
    private fun ensureColumnExists(columnDefinition: String) {
        try {
            db.conn.createStatement().use { statement ->
                statement.execute(
                    """
                    ALTER TABLE users
                    ADD COLUMN $columnDefinition
                    """.trimIndent()
                )
            }
        } catch (_: SQLException) {
        }
    }

    private fun ResultSet.toUser(): User =
        User(
            chatId = ChatId(getString("chat_id")),
            name = getString("name"),
            permission = Permission.fromString(getString("permission")),
            stage = Stage.fromString(getString("stage")),
            stageSaved = getString("stageSaved"),
            language = getString("language"),
            tokens = getLong("tokens"),
            maxTokens = getLong("max_tokens")
        )
}
