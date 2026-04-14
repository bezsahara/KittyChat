package org.bezsahara.kittychat.db

import org.bezsahara.kittychat.classes.ConversationData
import org.bezsahara.kittychat.classes.ConversationWithMessages
import org.bezsahara.kittychat.classes.MessageData
import org.bezsahara.kittybot.telegram.classes.chat.ChatId
import java.sql.ResultSet
import java.sql.Statement

class ConversationDB {

    context(db: Database)
    fun setup(): ConversationDB {
        db.conn.createStatement().use { statement ->
            statement.execute(
                """
                CREATE TABLE IF NOT EXISTS conversations (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    chat_id TEXT NOT NULL,
                    started INTEGER NOT NULL,
                    closed BOOLEAN NOT NULL
                )
                """.trimIndent()
            )
        }
        return this
    }

    context(db: Database)
    fun create(chatId: ChatId): ConversationData {
        val started = System.currentTimeMillis()

        db.conn.prepareStatement(
            """
            INSERT INTO conversations (chat_id, started, closed)
            VALUES (?, ?, ?)
            """.trimIndent(),
            Statement.RETURN_GENERATED_KEYS
        ).use { statement ->
            statement.setString(1, chatId.value)
            statement.setLong(2, started)
            statement.setBoolean(3, false)
            statement.executeUpdate()

            statement.generatedKeys.use { resultSet ->
                resultSet.next()
                return ConversationData(
                    id = resultSet.getLong(1),
                    chatId = chatId,
                    started = started,
                    closed = false
                )
            }
        }
    }

    context(db: Database)
    fun close(id: Long) {
        db.conn.prepareStatement(
            """
            UPDATE conversations
            SET closed = ?
            WHERE id == ?
            """.trimIndent()
        ).use { statement ->
            statement.setBoolean(1, true)
            statement.setLong(2, id)
            statement.executeUpdate()
        }
    }

    context(db: Database)
    fun getNotClosed(chatId: ChatId): List<ConversationData> {
        db.conn.prepareStatement(
            """
            SELECT id, chat_id, started, closed
            FROM conversations
            WHERE chat_id == ? AND closed == ?
            ORDER BY started DESC
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, chatId.value)
            statement.setBoolean(2, false)
            statement.executeQuery().use { resultSet ->
                val conversations = mutableListOf<ConversationData>()

                while (resultSet.next()) {
                    conversations += resultSet.toConversationData()
                }

                return conversations
            }
        }
    }

    context(db: Database)
    fun getWithMessages(id: Long): ConversationWithMessages? {
        val conversation = db.conn.prepareStatement(
            """
            SELECT id, chat_id, started, closed
            FROM conversations
            WHERE id == ?
            LIMIT 1
            """.trimIndent()
        ).use { statement ->
            statement.setLong(1, id)
            statement.executeQuery().use { resultSet ->
                if (resultSet.next()) resultSet.toConversationData() else null
            }
        } ?: return null

        val messages = db.conn.prepareStatement(
            """
            SELECT id, message_id, conversation_id, created
            FROM message_data
            WHERE conversation_id == ?
            ORDER BY created DESC
            """.trimIndent()
        ).use { statement ->
            statement.setLong(1, id)
            statement.executeQuery().use { resultSet ->
                val messages = mutableListOf<MessageData>()

                while (resultSet.next()) {
                    messages += resultSet.toMessageData()
                }

                messages
            }
        }

        return ConversationWithMessages(
            conversation = conversation,
            messages = messages
        )
    }

    private fun ResultSet.toConversationData(): ConversationData =
        ConversationData(
            id = getLong("id"),
            chatId = ChatId(getString("chat_id")),
            started = getLong("started"),
            closed = getBoolean("closed")
        )

    private fun ResultSet.toMessageData(): MessageData =
        MessageData(
            id = getLong("id"),
            messageId = getString("message_id"),
            conversationId = getLong("conversation_id"),
            created = getLong("created")
        )
}
