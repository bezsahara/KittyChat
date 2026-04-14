package org.bezsahara.kittychat.ai

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class ConvCentral(superJob: Job) {
    val job = SupervisorJob(superJob)
    val scope = CoroutineScope(job + Dispatchers.IO)
    val generatorId = AtomicLong(0)
    val map = ConcurrentHashMap<ConvKey, Job>()

    fun cancel(chatId: Long, messageId: Long): Boolean {
        val job = map[ConvKey(chatId, messageId)] ?: return false
        job.cancel()
        return true
    }

    fun launch(chatId: Long, messageId: Long, block: suspend CoroutineScope.() -> Unit) {
        val key = ConvKey(chatId, messageId)
        val j = scope.launch(block = block)
        map[key] = j
        j.invokeOnCompletion {
            map.remove(key)
        }
    }
}

data class ConvKey(
    val chatId: Long,
    val messageId: Long
)