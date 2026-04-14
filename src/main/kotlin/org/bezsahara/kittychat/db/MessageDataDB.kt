package org.bezsahara.kittychat.db

import org.bezsahara.kittychat.classes.MessageData
import java.sql.Statement

class MessageDataDB {

    context(db: Database)
    fun setup(): MessageDataDB {
        db.conn.createStatement().use { statement ->
            statement.execute(
                """
                CREATE TABLE IF NOT EXISTS message_data (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    message_id TEXT NOT NULL,
                    conversation_id INTEGER NOT NULL,
                    created INTEGER NOT NULL,
                    FOREIGN KEY (conversation_id) REFERENCES conversations(id)
                )
                """.trimIndent()
            )
        }
        return this
    }

    context(db: Database)
    fun create(messageId: String, conversationId: Long): MessageData {
        val created = System.currentTimeMillis()

        db.conn.prepareStatement(
            """
            INSERT INTO message_data (message_id, conversation_id, created)
            VALUES (?, ?, ?)
            """.trimIndent(),
            Statement.RETURN_GENERATED_KEYS
        ).use { statement ->
            statement.setString(1, messageId)
            statement.setLong(2, conversationId)
            statement.setLong(3, created)
            statement.executeUpdate()

            statement.generatedKeys.use { resultSet ->
                resultSet.next()
                return MessageData(
                    id = resultSet.getLong(1),
                    messageId = messageId,
                    conversationId = conversationId,
                    created = created
                )
            }
        }
    }
}
