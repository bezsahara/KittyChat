package org.bezsahara.kittychat.db

import org.bezsahara.kittychat.classes.AuthData
import org.bezsahara.kittybot.telegram.classes.chat.ChatId
import java.sql.ResultSet
import java.sql.Statement

class AuthDB {

    context(db: Database)
    fun setup(): AuthDB {
        db.conn.createStatement().use { statement ->
            statement.executeUpdate(
                """
                CREATE TABLE IF NOT EXISTS auth_data (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    pass TEXT NOT NULL,
                    created INTEGER NOT NULL,
                    revoked BOOLEAN NOT NULL,
                    type INTEGER NOT NULL,
                    usage TEXT NULL
                );
                
                -- Inserts base auth for admin
                insert into auth_data (id, pass, created, revoked, type, usage) values (
                    0, 'admin', 0, false, 2, null
                ) on conflict(id) do nothing;
                """.trimIndent()
            )
        }
        return this
    }

    context(db: Database)
    fun create(pass: String, type: Int): AuthData {
        val created = System.currentTimeMillis()

        db.conn.prepareStatement(
            """
            INSERT INTO auth_data (pass, created, revoked, type, usage)
            VALUES (?, ?, ?, ?, ?)
            """.trimIndent(),
            Statement.RETURN_GENERATED_KEYS
        ).use { statement ->
            statement.setString(1, pass)
            statement.setLong(2, created)
            statement.setBoolean(3, false)
            statement.setInt(4, type)
            statement.setString(5, null)
            statement.executeUpdate()

            statement.generatedKeys.use { resultSet ->
                resultSet.next()
                return AuthData(
                    id = resultSet.getLong(1),
                    pass = pass,
                    created = created,
                    revoked = false,
                    type = type,
                    usage = null
                )
            }
        }
    }

    context(db: Database)
    fun listAll(): List<AuthData> {
        db.conn.prepareStatement(
            """
            SELECT id, pass, created, revoked, type, usage
            FROM auth_data
            """.trimIndent()
        ).use { statement ->
            statement.executeQuery().use { resultSet ->
                val authData = mutableListOf<AuthData>()

                while (resultSet.next()) {
                    authData += resultSet.toAuthData()
                }

                return authData
            }
        }
    }

    context(db: Database)
    fun delete(id: Long) {
        db.conn.prepareStatement(
            """
            DELETE FROM auth_data
            WHERE id == ?
            """.trimIndent()
        ).use { statement ->
            statement.setLong(1, id)
            statement.executeUpdate()
        }
    }

    context(db: Database)
    fun revoke(id: Long) {
        db.conn.prepareStatement(
            """
            UPDATE auth_data
            SET revoked = ?
            WHERE id == ?
            """.trimIndent()
        ).use { statement ->
            statement.setBoolean(1, true)
            statement.setLong(2, id)
            statement.executeUpdate()
        }
    }

    context(db: Database)
    fun get(pass: String): AuthData? {
        db.conn.prepareStatement(
            """
            SELECT id, pass, created, revoked, type, usage
            FROM auth_data
            WHERE pass == ?
            LIMIT 1
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, pass)
            statement.executeQuery().use { resultSet ->
                return if (resultSet.next()) resultSet.toAuthData() else null
            }
        }
    }

    context(db: Database)
    fun setUsage(id: Long, chatId: ChatId) {
        db.conn.prepareStatement(
            """
            UPDATE auth_data
            SET usage = ?
            WHERE id == ?
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, chatId.value)
            statement.setLong(2, id)
            statement.executeUpdate()
        }
    }

    private fun ResultSet.toAuthData(): AuthData =
        AuthData(
            id = getLong("id"),
            pass = getString("pass"),
            created = getLong("created"),
            revoked = getBoolean("revoked"),
            type = getInt("type"),
            usage = getString("usage")?.let(::ChatId)
        )
}
