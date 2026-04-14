package org.bezsahara.kittychat.db

import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import org.bezsahara.kittychat.Properties
import java.sql.DriverManager
import java.util.concurrent.Executors

class Database(properties: Properties) {
    val conn = DriverManager.getConnection("jdbc:sqlite:${properties.dbPath}")

    val dispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    val userDb: UserDB = UserDB().setup()
    val authDb: AuthDB = AuthDB().setup()
    val conversationDb: ConversationDB = ConversationDB().setup()
    val messageDataDb: MessageDataDB = MessageDataDB().setup()
}


/** Blocking transaction. */
fun <T> Database.transaction(block: Database.() -> T): T {
    val prevAutoCommit = conn.autoCommit
    conn.autoCommit = false
    return try {
        val result = block()
        conn.commit()
        result
    } catch (t: Throwable) {
        try { conn.rollback() } catch (er: Throwable) { t.addSuppressed(er) }
        throw t
    } finally {
        try { conn.autoCommit = prevAutoCommit } catch (_: Throwable) {}
    }
}

/** Suspending transaction: runs the blocking JDBC work on dbDispatcher. */
suspend fun <T> Database.transactionSuspend(block: Database.() -> T): T = withContext(dispatcher) {
    val prevAutoCommit = conn.autoCommit
    conn.autoCommit = false
    try {
        val result = block()
        conn.commit()
        result
    } catch (t: Throwable) {
        try { conn.rollback() } catch (er: Throwable) { t.addSuppressed(er) }
        throw t
    } finally {
        try { conn.autoCommit = prevAutoCommit } catch (_: Throwable) {}
    }
}
