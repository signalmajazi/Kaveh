package ir.kaveh.browser.proxy

/**
 * Tiny dependency-free JSON reader/writer so config building and link parsing stay pure Kotlin
 * and can be unit-tested on the JVM without Android's stubbed org.json.
 */
sealed class JsonValue {
    data class Obj(val map: LinkedHashMap<String, JsonValue>) : JsonValue() {
        operator fun get(key: String): JsonValue? = map[key]
        fun str(key: String): String? = (map[key] as? Str)?.value
        fun int(key: String): Int? = (map[key] as? Num)?.let { it.value.toInt() }
        fun boolean(key: String): Boolean? = (map[key] as? Bool)?.value
        fun obj(key: String): Obj? = map[key] as? Obj
        fun arr(key: String): Arr? = map[key] as? Arr
    }
    data class Arr(val items: List<JsonValue>) : JsonValue()
    data class Str(val value: String) : JsonValue()
    data class Num(val value: Double) : JsonValue()
    data class Bool(val value: Boolean) : JsonValue()
    object Null : JsonValue()
}

object Json {
    fun obj(vararg pairs: Pair<String, Any?>): JsonValue.Obj {
        val map = LinkedHashMap<String, JsonValue>()
        for ((k, v) in pairs) map[k] = wrap(v)
        return JsonValue.Obj(map)
    }

    fun arr(items: List<Any?>): JsonValue.Arr = JsonValue.Arr(items.map { wrap(it) })

    fun wrap(value: Any?): JsonValue = when (value) {
        null -> JsonValue.Null
        is JsonValue -> value
        is String -> JsonValue.Str(value)
        is Boolean -> JsonValue.Bool(value)
        is Number -> JsonValue.Num(value.toDouble())
        is Map<*, *> -> JsonValue.Obj(LinkedHashMap<String, JsonValue>().also { m ->
            for ((k, v) in value) m[k.toString()] = wrap(v)
        })
        is List<*> -> JsonValue.Arr(value.map { wrap(it) })
        else -> JsonValue.Str(value.toString())
    }

    fun stringify(value: JsonValue): String = StringBuilder().also { write(it, value) }.toString()

    private fun write(sb: StringBuilder, value: JsonValue) {
        when (value) {
            is JsonValue.Obj -> {
                sb.append('{')
                var first = true
                for ((k, v) in value.map) {
                    if (!first) sb.append(',')
                    first = false
                    quote(sb, k)
                    sb.append(':')
                    write(sb, v)
                }
                sb.append('}')
            }
            is JsonValue.Arr -> {
                sb.append('[')
                value.items.forEachIndexed { i, v ->
                    if (i > 0) sb.append(',')
                    write(sb, v)
                }
                sb.append(']')
            }
            is JsonValue.Str -> quote(sb, value.value)
            is JsonValue.Num -> {
                val d = value.value
                if (d == Math.floor(d) && !d.isInfinite() && Math.abs(d) < 1e15) {
                    sb.append(d.toLong().toString())
                } else {
                    sb.append(d.toString())
                }
            }
            is JsonValue.Bool -> sb.append(if (value.value) "true" else "false")
            JsonValue.Null -> sb.append("null")
        }
    }

    private fun quote(sb: StringBuilder, text: String) {
        sb.append('"')
        for (ch in text) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) sb.append("\\u%04x".format(ch.code)) else sb.append(ch)
            }
        }
        sb.append('"')
    }

    fun parse(text: String): JsonValue? {
        val parser = Parser(text)
        return runCatching {
            val v = parser.value()
            parser.skipWs()
            if (parser.i != text.length) throw IllegalArgumentException("trailing")
            v
        }.getOrNull()
    }

    private class Parser(val s: String) {
        var i = 0

        fun skipWs() {
            while (i < s.length && s[i].isWhitespace()) i++
        }

        fun value(): JsonValue {
            skipWs()
            if (i >= s.length) throw IllegalArgumentException("eof")
            return when (s[i]) {
                '{' -> obj()
                '[' -> arr()
                '"' -> JsonValue.Str(str())
                't', 'f' -> bool()
                'n' -> {
                    if (!s.startsWith("null", i)) throw IllegalArgumentException("null")
                    i += 4
                    JsonValue.Null
                }
                else -> num()
            }
        }

        fun obj(): JsonValue.Obj {
            i++
            val map = LinkedHashMap<String, JsonValue>()
            skipWs()
            if (s.getOrNull(i) == '}') { i++; return JsonValue.Obj(map) }
            while (true) {
                skipWs()
                val k = str()
                skipWs()
                if (s.getOrNull(i) != ':') throw IllegalArgumentException("colon")
                i++
                map[k] = value()
                skipWs()
                when (s.getOrNull(i)) {
                    ',' -> i++
                    '}' -> { i++; return JsonValue.Obj(map) }
                    else -> throw IllegalArgumentException("obj")
                }
            }
        }

        fun arr(): JsonValue.Arr {
            i++
            val list = ArrayList<JsonValue>()
            skipWs()
            if (s.getOrNull(i) == ']') { i++; return JsonValue.Arr(list) }
            while (true) {
                list.add(value())
                skipWs()
                when (s.getOrNull(i)) {
                    ',' -> i++
                    ']' -> { i++; return JsonValue.Arr(list) }
                    else -> throw IllegalArgumentException("arr")
                }
            }
        }

        fun str(): String {
            if (s.getOrNull(i) != '"') throw IllegalArgumentException("str")
            i++
            val sb = StringBuilder()
            while (i < s.length) {
                val ch = s[i++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        when (val e = s[i++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                sb.append(s.substring(i, i + 4).toInt(16).toChar())
                                i += 4
                            }
                            else -> sb.append(e)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("unterminated")
        }

        fun bool(): JsonValue {
            if (s.startsWith("true", i)) { i += 4; return JsonValue.Bool(true) }
            if (s.startsWith("false", i)) { i += 5; return JsonValue.Bool(false) }
            throw IllegalArgumentException("bool")
        }

        fun num(): JsonValue {
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
            if (i == start) throw IllegalArgumentException("num")
            val d = s.substring(start, i).toDoubleOrNull() ?: throw IllegalArgumentException("num")
            return JsonValue.Num(d)
        }
    }
}
