package org.bezsahara.kittychat.bot.admin

data class ParsedBotCall(
    val method: BotMethod,
    val arguments: List<Any?>,
)

fun parseBotCall(line: String): ParsedBotCall = BotCallParser(line).parse()

fun parseBotCall(line: String, availableMethods: Iterable<BotMethod>): ParsedBotCall {
    val parsed = parseBotCall(line)
    val inferredTypes = parsed.method.args.map { it.type }

    val matches = availableMethods
        .filter { it.name == parsed.method.name && it.args.size == inferredTypes.size }
        .mapNotNull { method ->
            try {
                val coercedArgs = inferredTypes.indices.map { index ->
                    coerceToDeclaredType(
                        value = parsed.arguments[index],
                        from = inferredTypes[index],
                        to = method.args[index].type,
                    )
                }
                ParsedBotCall(method, coercedArgs)
            } catch (_: IllegalArgumentException) {
                null
            }
        }
        .toList()

    return when (matches.size) {
        1 -> matches.single()
        0 -> throw IllegalArgumentException(
            "No matching BotMethod for '${parsed.method.name}' with argument types ${inferredTypes.joinToString()}"
        )
        else -> throw IllegalArgumentException(
            "Ambiguous BotMethod for '${parsed.method.name}' with argument types ${inferredTypes.joinToString()}"
        )
    }
}

private fun coerceToDeclaredType(value: Any?, from: BotType, to: BotType): Any? = when {
    from == to -> value
    from == BotType.Long && to == BotType.Double -> (value as kotlin.Long).toDouble()
    from is BotType.List && to is BotType.List -> {
        val items = value as List<*>
        items.map { coerceToDeclaredType(it, from.type, to.type) }
    }
    else -> throw IllegalArgumentException("Cannot use $from where $to is expected")
}

private enum class SeparatorMode {
    COMMA,
    WHITESPACE,
}

private data class TypedValue(
    val value: Any?,
    val type: BotType,
)

private class BotCallParser(private val text: String) {
    private var index: Int = 0

    fun parse(): ParsedBotCall {
        skipWhitespace()
        val methodName = parseMethodName()

        val whitespaceAfterName = skipWhitespace()
        val args = when {
            isEof() -> emptyList()
            whitespaceAfterName == 0 -> fail("Expected whitespace after method name")
            else -> parseTopLevelArguments()
        }

        skipWhitespace()
        if (!isEof()) {
            fail("Unexpected trailing input")
        }

        return ParsedBotCall(
            method = BotMethod(
                name = methodName,
                args = args.map { value ->
                    BotParam(type = value.type)
                },
            ),
            arguments = args.map { it.value },
        )
    }

    private fun parseTopLevelArguments(): List<TypedValue> {
        val args = mutableListOf<TypedValue>()
        args += parseValue()

        var separatorMode: SeparatorMode? = null

        while (true) {
            val whitespaceCount = skipWhitespace()
            if (isEof()) {
                return args
            }

            when (separatorMode) {
                null -> {
                    if (peek() == ',') {
                        separatorMode = SeparatorMode.COMMA
                        index++
                        skipWhitespace()
                        ensureValueCanStart("Expected argument after ','")
                        args += parseValue()
                    } else {
                        if (whitespaceCount == 0) {
                            fail("Expected whitespace or ',' between arguments")
                        }
                        separatorMode = SeparatorMode.WHITESPACE
                        args += parseValue()
                    }
                }

                SeparatorMode.COMMA -> {
                    if (peek() != ',') {
                        fail("After using ',' once, all later top-level arguments must also use ','")
                    }
                    index++
                    skipWhitespace()
                    ensureValueCanStart("Expected argument after ','")
                    args += parseValue()
                }

                SeparatorMode.WHITESPACE -> {
                    if (peek() == ',') {
                        fail("Commas are not allowed after choosing whitespace-separated arguments")
                    }
                    if (whitespaceCount == 0) {
                        fail("Expected whitespace between arguments")
                    }
                    args += parseValue()
                }
            }
        }
    }

    private fun parseValue(): TypedValue {
        if (isEof()) {
            fail("Expected value")
        }

        return when (peek()) {
            '"' -> TypedValue(parseQuotedString(), BotType.String)
            '[' -> parseList()
            else -> parseAtom()
        }
    }

    private fun parseQuotedString(): String {
        expect('"')
        val out = StringBuilder()

        while (!isEof()) {
            val ch = text[index++]
            when (ch) {
                '"' -> return out.toString()
                '\\' -> {
                    if (isEof()) {
                        fail("Unterminated escape sequence")
                    }
                    val escaped = text[index++]
                    out.append(
                        when (escaped) {
                            '"' -> '"'
                            '\\' -> '\\'
                            'n' -> '\n'
                            'r' -> '\r'
                            't' -> '\t'
                            else -> escaped
                        }
                    )
                }
                else -> out.append(ch)
            }
        }

        fail("Unterminated string literal")
    }

    private fun parseList(): TypedValue {
        expect('[')
        skipWhitespace()

        if (!isEof() && peek() == ']') {
            index++
            return TypedValue(emptyList<Any?>(), BotType.List(BotType.Void))
        }

        val items = mutableListOf<TypedValue>()
        items += parseValue()

        while (true) {
            skipWhitespace()
            if (isEof()) {
                fail("Unterminated list")
            }

            when (peek()) {
                ']' -> {
                    index++
                    break
                }
                ',' -> {
                    index++
                    skipWhitespace()
                    ensureValueCanStart("Expected list item after ','")
                    items += parseValue()
                }
                else -> fail("List items must be separated by ','")
            }
        }

        val commonItemType = items.map { it.type }.reduce(::mergeTypes)
        val normalizedItems = items.map { normalizeValue(it.value, it.type, commonItemType) }

        return TypedValue(
            value = normalizedItems,
            type = BotType.List(commonItemType),
        )
    }

    private fun parseAtom(): TypedValue {
        val start = index
        while (!isEof()) {
            val ch = peek()
            if (ch.isWhitespace() || ch == ',' || ch == ']') {
                break
            }
            index++
        }

        if (start == index) {
            fail("Expected value")
        }

        val token = text.substring(start, index)

        token.toLongOrNull()?.let { return TypedValue(it, BotType.Long) }
        token.toDoubleOrNull()?.let { return TypedValue(it, BotType.Double) }
        return TypedValue(token, BotType.String)
    }

    private fun parseMethodName(): String {
        val start = index
        while (!isEof() && !peek().isWhitespace()) {
            index++
        }

        if (start == index) {
            fail("Expected method name")
        }

        val name = text.substring(start, index)
        if (name.any { it == '"' || it == '[' || it == ']' || it == ',' }) {
            fail("Invalid method name: '$name'")
        }
        return name
    }

    private fun mergeTypes(left: BotType, right: BotType): BotType = when {
        left == right -> left
        left == BotType.Void -> right
        right == BotType.Void -> left
        (left == BotType.Long && right == BotType.Double) ||
                (left == BotType.Double && right == BotType.Long) -> BotType.Double
        left is BotType.List && right is BotType.List -> BotType.List(mergeTypes(left.type, right.type))
        else -> fail("Incompatible list item types: $left and $right")
    }

    private fun normalizeValue(value: Any?, from: BotType, to: BotType): Any? = when {
        from == to -> value
        from == BotType.Long && to == BotType.Double -> (value as kotlin.Long).toDouble()
        from is BotType.List && to is BotType.List -> {
            val items = value as List<*>
            items.map { normalizeValue(it, from.type, to.type) }
        }
        else -> fail("Cannot normalize value from $from to $to")
    }

    private fun ensureValueCanStart(message: String) {
        if (isEof() || peek() == ',' || peek() == ']') {
            fail(message)
        }
    }

    private fun skipWhitespace(): Int {
        val start = index
        while (!isEof() && peek().isWhitespace()) {
            index++
        }
        return index - start
    }

    private fun expect(ch: Char) {
        if (isEof() || peek() != ch) {
            fail("Expected '$ch'")
        }
        index++
    }

    private fun peek(): Char = text[index]

    private fun isEof(): Boolean = index >= text.length

    private fun fail(message: String): Nothing {
        throw IllegalArgumentException("$message at index $index in: $text")
    }
}