package org.bezsahara.kittychat.bot.admin

import org.bezsahara.kittybot.bot.dispatchers.y.scopes.HandlerScope
import org.bezsahara.kittybot.telegram.classes.core.update.MessageUpdate
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType
import java.util.concurrent.ConcurrentHashMap

class CommandStore(val commands: Commands) {
    private val map = hashMapOf<BotMethod, MethodHandle>()

    init {
        build()
    }

    suspend fun locateExec(line: String, scope: HandlerScope<MessageUpdate>) {
        val executable = getExecutable(line)
        executable.apply {
            scope.apply {
                execute()
            }
        }
    }

    private fun getExecutable(line: String): ExecBlock {
        val res = parseBotCall(line)
        val mh = map[res.method] ?: error("MethodHandle not found! for descriptor of ${res.method.toDescString()}")

        return mh.invokeExact((res.arguments as java.util.ArrayList<Any?>).toArray()) as ExecBlock
    }

    private fun build() {
        val lookup = MethodHandles.lookup()
        val clazz = commands::class.java

        clazz.declaredMethods.forEach { method ->
            method.getAnnotation(BotCommand::class.java) ?: return@forEach
            require(method.returnType == ExecBlock::class.java)
            val params = method.parameters.map { param ->
                BotParam(botTypeOf(param.parameterizedType))
            }
            val botMethod = BotMethod(method.name, params)
            val bound = lookup.unreflect(method).bindTo(commands)
            map[botMethod] = bound.asSpreader(Array<Any?>::class.java, params.size)
        }
    }

    private fun botTypeOf(type: Type): BotType {
        return when (type) {
            is Class<*> -> type.toBotType()
            is ParameterizedType -> {
                val baseType = (type.rawType as Class<*>)
                if (baseType != List::class.java) {
                    error("Only List types are supported with params")
                }
                BotType.List(botTypeOf(type.actualTypeArguments[0]))
            }
            is WildcardType -> {
                botTypeOf(type.upperBounds.first())
            }
            else -> error("Unsupported type $type || ${type.javaClass}")
        }
    }

    private fun Class<*>.toBotType(): BotType {
        return when (this) {
            Int::class.java, Int::class.javaObjectType, Long::class.java, Long::class.javaObjectType -> BotType.Long
            Float::class.java, Float::class.javaObjectType, Double::class.java, Double::class.javaObjectType -> BotType.Double
            String::class.java -> BotType.String
            Void.TYPE -> BotType.Void
            else -> error("Bot type of not supported class $this")
        }
    }
}

data class BotMethod(
    val name: String,
    val args: List<BotParam>
)

data class BotParam(
    val type: BotType,
)

sealed interface BotType {
    data object Long : BotType
    data object Double : BotType
    data object String : BotType
    data object Void : BotType
    data class List(val type: BotType) : BotType
}

interface Commands


fun interface ExecBlock {
    suspend fun HandlerScope<MessageUpdate>.execute()
}

@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION)
annotation class BotCommand


fun BotMethod.toDescString(): String {
    return "$name(${args.joinToString(", ") { it.type.toDescString() }})"
}

fun BotType.toDescString(): String {
    return when (this) {
        BotType.Double -> "Double"
        BotType.Long -> "Long"
        BotType.String -> "String"
        BotType.Void -> "V"
        is BotType.List -> "[${type.toDescString()}"
    }
}