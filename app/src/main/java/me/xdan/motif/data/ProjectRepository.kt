package me.xdan.motif.data

import me.xdan.motif.model.FillStyle
import me.xdan.motif.model.MotifLayer
import me.xdan.motif.model.PaletteRole
import me.xdan.motif.model.ShapeKind
import me.xdan.motif.model.WallpaperProject
import java.io.File

/**
 * Pure Kotlin JSON codec + local file repository for Motif wallpaper projects.
 * Avoids Android's org.json runtime dependency so JVM unit tests run without mocks.
 */
object ProjectCodec {
    fun encode(project: WallpaperProject): String = buildString {
        append("{\n")
        append("  \"id\": ").append(quote(project.id)).append(",\n")
        append("  \"name\": ").append(quote(project.name)).append(",\n")
        append("  \"widthPx\": ").append(project.widthPx).append(",\n")
        append("  \"heightPx\": ").append(project.heightPx).append(",\n")
        append("  \"seedArgb\": ").append(project.seedArgb).append(",\n")
        append("  \"dark\": ").append(project.dark).append(",\n")
        append("  \"backgroundRole\": ").append(quote(project.backgroundRole.name)).append(",\n")
        append("  \"updatedAtMs\": ").append(project.updatedAtMs).append(",\n")
        append("  \"layers\": [\n")
        project.layers.forEachIndexed { idx, layer ->
            append("    {\n")
            append("      \"id\": ").append(quote(layer.id)).append(",\n")
            append("      \"name\": ").append(quote(layer.name)).append(",\n")
            append("      \"kind\": ").append(quote(layer.kind.name)).append(",\n")
            append("      \"xFrac\": ").append(layer.xFrac).append(",\n")
            append("      \"yFrac\": ").append(layer.yFrac).append(",\n")
            append("      \"widthFrac\": ").append(layer.widthFrac).append(",\n")
            append("      \"heightFrac\": ").append(layer.heightFrac).append(",\n")
            append("      \"rotationDeg\": ").append(layer.rotationDeg).append(",\n")
            append("      \"cornerFrac\": ").append(layer.cornerFrac).append(",\n")
            append("      \"sides\": ").append(layer.sides).append(",\n")
            append("      \"opacity\": ").append(layer.opacity).append(",\n")
            append("      \"strokeFrac\": ").append(layer.strokeFrac).append(",\n")
            append("      \"fillStyle\": ").append(quote(layer.fillStyle.name)).append(",\n")
            append("      \"colorRole\": ").append(quote(layer.colorRole.name)).append(",\n")
            if (layer.customColorArgb != null) {
                append("      \"customColorArgb\": ").append(layer.customColorArgb).append(",\n")
            }
            append("      \"visible\": ").append(layer.visible).append("\n")
            append("    }")
            if (idx < project.layers.lastIndex) append(",")
            append("\n")
        }
        append("  ]\n")
        append("}")
    }

    @Suppress("UNCHECKED_CAST")
    fun decode(json: String): WallpaperProject {
        val root = MiniJsonParser(json).parseValue() as? Map<String, Any?>
            ?: throw IllegalArgumentException("Expected root JSON object")
        val rawLayers = root["layers"] as? List<Any?> ?: emptyList()
        val layers = rawLayers.mapIndexedNotNull { idx, item ->
            val l = item as? Map<String, Any?> ?: return@mapIndexedNotNull null
            val id = l["id"] as? String ?: return@mapIndexedNotNull null
            MotifLayer(
                id = id,
                name = (l["name"] as? String) ?: "Layer ${idx + 1}",
                kind = runCatching { ShapeKind.valueOf(l["kind"] as? String ?: "CIRCLE") }
                    .getOrDefault(ShapeKind.CIRCLE),
                xFrac = (l["xFrac"] as? Number)?.toFloat() ?: 0.5f,
                yFrac = (l["yFrac"] as? Number)?.toFloat() ?: 0.5f,
                widthFrac = (l["widthFrac"] as? Number)?.toFloat() ?: 0.3f,
                heightFrac = (l["heightFrac"] as? Number)?.toFloat() ?: 0.3f,
                rotationDeg = (l["rotationDeg"] as? Number)?.toFloat() ?: 0f,
                cornerFrac = (l["cornerFrac"] as? Number)?.toFloat() ?: 0.28f,
                sides = (l["sides"] as? Number)?.toInt() ?: 6,
                opacity = (l["opacity"] as? Number)?.toFloat() ?: 1f,
                strokeFrac = (l["strokeFrac"] as? Number)?.toFloat() ?: 0.018f,
                fillStyle = runCatching { FillStyle.valueOf(l["fillStyle"] as? String ?: "SOLID") }
                    .getOrDefault(FillStyle.SOLID),
                colorRole = runCatching { PaletteRole.valueOf(l["colorRole"] as? String ?: "PRIMARY") }
                    .getOrDefault(PaletteRole.PRIMARY),
                customColorArgb = (l["customColorArgb"] as? Number)?.toInt(),
                visible = (l["visible"] as? Boolean) ?: true,
            )
        }
        return WallpaperProject(
            id = root["id"] as? String ?: throw IllegalArgumentException("Missing project id"),
            name = (root["name"] as? String) ?: "Untitled",
            widthPx = (root["widthPx"] as? Number)?.toInt() ?: 1080,
            heightPx = (root["heightPx"] as? Number)?.toInt() ?: 2340,
            seedArgb = (root["seedArgb"] as? Number)?.toInt() ?: 0xFF006A6A.toInt(),
            dark = (root["dark"] as? Boolean) ?: false,
            backgroundRole = runCatching { PaletteRole.valueOf(root["backgroundRole"] as? String ?: "PRIMARY") }
                .getOrDefault(PaletteRole.PRIMARY),
            layers = layers,
            updatedAtMs = (root["updatedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
        )
    }

    private fun quote(s: String): String = buildString {
        append('"')
        for (ch in s) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }
}

private class MiniJsonParser(private val src: String) {
    private var i = 0

    fun parseValue(): Any? {
        skipWs()
        if (i >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
        return when (src[i]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> { expect("true"); true }
            'f' -> { expect("false"); false }
            'n' -> { expect("null"); null }
            else -> parseNumber()
        }
    }

    private fun parseObject(): Map<String, Any?> {
        expect("{")
        val map = LinkedHashMap<String, Any?>()
        skipWs()
        if (peek() == '}') { i++; return map }
        while (true) {
            skipWs()
            val key = parseString()
            skipWs()
            expect(":")
            map[key] = parseValue()
            skipWs()
            when (peek()) {
                ',' -> i++
                '}' -> { i++; return map }
                else -> throw IllegalArgumentException("Expected ',' or '}' at $i")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        expect("[")
        val list = ArrayList<Any?>()
        skipWs()
        if (peek() == ']') { i++; return list }
        while (true) {
            list.add(parseValue())
            skipWs()
            when (peek()) {
                ',' -> i++
                ']' -> { i++; return list }
                else -> throw IllegalArgumentException("Expected ',' or ']' at $i")
            }
        }
    }

    private fun parseString(): String {
        expect("\"")
        val sb = StringBuilder()
        while (i < src.length) {
            val ch = src[i++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (i >= src.length) throw IllegalArgumentException("Unterminated escape")
                    when (val esc = src[i++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val hex = src.substring(i, i + 4)
                            i += 4
                            sb.append(hex.toInt(16).toChar())
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(ch)
            }
        }
        throw IllegalArgumentException("Unterminated string")
    }

    private fun parseNumber(): Number {
        val start = i
        if (peek() == '-') i++
        while (i < src.length && src[i] in '0'..'9') i++
        var isFloat = false
        if (peek() == '.') {
            isFloat = true
            i++
            while (i < src.length && src[i] in '0'..'9') i++
        }
        if (peek() == 'e' || peek() == 'E') {
            isFloat = true
            i++
            if (peek() == '+' || peek() == '-') i++
            while (i < src.length && src[i] in '0'..'9') i++
        }
        val raw = src.substring(start, i)
        return if (isFloat) raw.toDouble() else raw.toLong()
    }

    private fun skipWs() {
        while (i < src.length && src[i] in " \t\r\n") i++
    }

    private fun peek(): Char? = if (i < src.length) src[i] else null

    private fun expect(token: String) {
        if (!src.startsWith(token, i)) {
            throw IllegalArgumentException("Expected '$token' at $i")
        }
        i += token.length
    }
}

class ProjectRepository(private val dir: File) {
    init { dir.mkdirs() }

    private fun fileFor(id: String): File {
        val safe = id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(dir, "$safe.motif.json")
    }

    fun list(): List<WallpaperProject> =
        dir.listFiles { f -> f.isFile && f.name.endsWith(".motif.json") }
            ?.mapNotNull { f -> runCatching { ProjectCodec.decode(f.readText()) }.getOrNull() }
            ?.sortedByDescending { it.updatedAtMs }
            .orEmpty()

    fun load(id: String): WallpaperProject? {
        val f = fileFor(id)
        if (!f.isFile) return null
        return runCatching { ProjectCodec.decode(f.readText()) }.getOrNull()
    }

    fun save(project: WallpaperProject): WallpaperProject {
        val stamped = project.copy(updatedAtMs = System.currentTimeMillis())
        dir.mkdirs()
        fileFor(stamped.id).writeText(ProjectCodec.encode(stamped))
        return stamped
    }

    fun delete(id: String): Boolean = fileFor(id).delete()
}
