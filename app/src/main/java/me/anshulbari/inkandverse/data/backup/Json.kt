package me.anshulbari.inkandverse.data.backup

/**
 * A minimal JSON reader/writer, just enough for the backup format.
 *
 * The app deliberately carries no JSON library: backup is the one place
 * structured text leaves the database, and a small, fully tested codec
 * keeps that surface auditable. Numbers keep their raw token so a
 * parsed file re-serialises byte-for-byte in canonical form, which is
 * what the backup checksum is computed over.
 */
sealed interface JsonValue {
    data class Obj(val entries: LinkedHashMap<String, JsonValue>) : JsonValue {
        operator fun get(key: String): JsonValue? = entries[key]
    }

    data class Arr(val items: List<JsonValue>) : JsonValue
    data class Str(val value: String) : JsonValue
    data class Num(val raw: String) : JsonValue {
        fun toLongOrNull(): Long? = raw.toLongOrNull()
        fun toDoubleOrNull(): Double? = raw.toDoubleOrNull()
    }

    data class Bool(val value: Boolean) : JsonValue
    data object Null : JsonValue
}

class JsonParseException(message: String) : Exception(message)

object Json {

    /** Parses [text] as one JSON value; trailing content is an error. */
    fun parse(text: String): JsonValue {
        val parser = Parser(text)
        parser.skipWhitespace()
        val value = parser.parseValue(depth = 0)
        parser.skipWhitespace()
        if (!parser.atEnd()) {
            throw JsonParseException(
                "Unexpected content after the JSON value at " +
                    "character ${parser.position}.",
            )
        }
        return value
    }

    /** Compact, deterministic serialisation (the checksum form). */
    fun write(value: JsonValue): String = buildString { writeValue(value, null, 0) }

    /** Human-readable serialisation for the file the writer keeps. */
    fun writePretty(value: JsonValue): String =
        buildString { writeValue(value, "  ", 0) } + "\n"

    private fun StringBuilder.writeValue(
        value: JsonValue,
        indent: String?,
        depth: Int,
    ) {
        when (value) {
            is JsonValue.Obj -> {
                if (value.entries.isEmpty()) {
                    append("{}")
                    return
                }
                append('{')
                value.entries.entries.forEachIndexed { index, (key, child) ->
                    if (index > 0) append(',')
                    if (indent != null) {
                        append('\n').append(indent.repeat(depth + 1))
                    }
                    writeString(key)
                    append(':')
                    if (indent != null) append(' ')
                    writeValue(child, indent, depth + 1)
                }
                if (indent != null) {
                    append('\n').append(indent.repeat(depth))
                }
                append('}')
            }
            is JsonValue.Arr -> {
                if (value.items.isEmpty()) {
                    append("[]")
                    return
                }
                append('[')
                value.items.forEachIndexed { index, child ->
                    if (index > 0) append(',')
                    if (indent != null) {
                        append('\n').append(indent.repeat(depth + 1))
                    }
                    writeValue(child, indent, depth + 1)
                }
                if (indent != null) {
                    append('\n').append(indent.repeat(depth))
                }
                append(']')
            }
            is JsonValue.Str -> writeString(value.value)
            is JsonValue.Num -> append(value.raw)
            is JsonValue.Bool -> append(if (value.value) "true" else "false")
            JsonValue.Null -> append("null")
        }
    }

    private fun StringBuilder.writeString(text: String) {
        append('"')
        for (char in text) {
            when (char) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (char < ' ') {
                    append("\\u%04x".format(char.code))
                } else {
                    append(char)
                }
            }
        }
        append('"')
    }

    private class Parser(private val text: String) {
        var position: Int = 0
            private set

        fun atEnd(): Boolean = position >= text.length

        fun skipWhitespace() {
            while (!atEnd() && text[position] in " \t\n\r") position++
        }

        private fun fail(reason: String): Nothing =
            throw JsonParseException("$reason at character $position.")

        private fun peek(): Char =
            if (atEnd()) fail("Unexpected end of input") else text[position]

        fun parseValue(depth: Int): JsonValue {
            if (depth > MAX_DEPTH) fail("JSON is nested too deeply")
            return when (val char = peek()) {
                '{' -> parseObject(depth)
                '[' -> parseArray(depth)
                '"' -> JsonValue.Str(parseString())
                't' -> parseLiteral("true", JsonValue.Bool(true))
                'f' -> parseLiteral("false", JsonValue.Bool(false))
                'n' -> parseLiteral("null", JsonValue.Null)
                '-', in '0'..'9' -> parseNumber()
                else -> fail("Unexpected character '$char'")
            }
        }

        private fun parseObject(depth: Int): JsonValue.Obj {
            position++ // '{'
            val entries = LinkedHashMap<String, JsonValue>()
            skipWhitespace()
            if (!atEnd() && text[position] == '}') {
                position++
                return JsonValue.Obj(entries)
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') fail("Expected an object key")
                val key = parseString()
                if (entries.containsKey(key)) {
                    fail("Duplicate key \"$key\"")
                }
                skipWhitespace()
                if (peek() != ':') fail("Expected ':' after object key")
                position++
                skipWhitespace()
                entries[key] = parseValue(depth + 1)
                skipWhitespace()
                when (peek()) {
                    ',' -> position++
                    '}' -> {
                        position++
                        return JsonValue.Obj(entries)
                    }
                    else -> fail("Expected ',' or '}' in object")
                }
            }
        }

        private fun parseArray(depth: Int): JsonValue.Arr {
            position++ // '['
            val items = mutableListOf<JsonValue>()
            skipWhitespace()
            if (!atEnd() && text[position] == ']') {
                position++
                return JsonValue.Arr(items)
            }
            while (true) {
                skipWhitespace()
                items += parseValue(depth + 1)
                skipWhitespace()
                when (peek()) {
                    ',' -> position++
                    ']' -> {
                        position++
                        return JsonValue.Arr(items)
                    }
                    else -> fail("Expected ',' or ']' in array")
                }
            }
        }

        private fun parseString(): String {
            position++ // opening quote
            val result = StringBuilder()
            while (true) {
                if (atEnd()) fail("Unterminated string")
                when (val char = text[position++]) {
                    '"' -> return result.toString()
                    '\\' -> result.append(parseEscape())
                    else -> {
                        if (char < ' ') {
                            fail("Unescaped control character in string")
                        }
                        result.append(char)
                    }
                }
            }
        }

        private fun parseEscape(): String {
            if (atEnd()) fail("Unterminated escape")
            return when (val char = text[position++]) {
                '"' -> "\""
                '\\' -> "\\"
                '/' -> "/"
                'b' -> "\b"
                'f' -> "\u000C"
                'n' -> "\n"
                'r' -> "\r"
                't' -> "\t"
                'u' -> parseUnicodeEscape()
                else -> fail("Unknown escape '\\$char'")
            }
        }

        private fun parseUnicodeEscape(): String {
            val first = parseHexQuad()
            // A high surrogate must be followed by its low half; a lone
            // surrogate would corrupt the restored text silently.
            if (first in 0xD800..0xDBFF) {
                if (position + 1 < text.length &&
                    text[position] == '\\' && text[position + 1] == 'u'
                ) {
                    position += 2
                    val second = parseHexQuad()
                    if (second in 0xDC00..0xDFFF) {
                        val codePoint = 0x10000 +
                            ((first - 0xD800) shl 10) + (second - 0xDC00)
                        return String(Character.toChars(codePoint))
                    }
                    fail("High surrogate not followed by a low surrogate")
                }
                fail("Lone high surrogate in string")
            }
            if (first in 0xDC00..0xDFFF) fail("Lone low surrogate in string")
            return first.toChar().toString()
        }

        private fun parseHexQuad(): Int {
            if (position + 4 > text.length) fail("Truncated \\u escape")
            val hex = text.substring(position, position + 4)
            val value = hex.toIntOrNull(16)
                ?: fail("Invalid \\u escape \"$hex\"")
            position += 4
            return value
        }

        private fun parseLiteral(word: String, value: JsonValue): JsonValue {
            if (!text.startsWith(word, position)) {
                fail("Expected '$word'")
            }
            position += word.length
            return value
        }

        private fun parseNumber(): JsonValue.Num {
            val start = position
            if (peek() == '-') position++
            if (atEnd()) fail("Truncated number")
            when {
                text[position] == '0' -> position++
                text[position] in '1'..'9' -> {
                    while (!atEnd() && text[position].isDigit()) position++
                }
                else -> fail("Invalid number")
            }
            if (!atEnd() && text[position] == '.') {
                position++
                if (atEnd() || !text[position].isDigit()) {
                    fail("Invalid number fraction")
                }
                while (!atEnd() && text[position].isDigit()) position++
            }
            if (!atEnd() && text[position] in "eE") {
                position++
                if (!atEnd() && text[position] in "+-") position++
                if (atEnd() || !text[position].isDigit()) {
                    fail("Invalid number exponent")
                }
                while (!atEnd() && text[position].isDigit()) position++
            }
            return JsonValue.Num(text.substring(start, position))
        }

        private companion object {
            const val MAX_DEPTH = 64
        }
    }
}
