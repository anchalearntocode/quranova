package id.quranova.app.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Parsing file whitelist mahasiswa (CSV atau .xlsx sheet pertama) tanpa pustaka baru.
 * Format kolom: nama, nim, gender (urutan bebas; nama kolom tidak peka huruf besar/kecil).
 */
object WhitelistImport {

    sealed interface Row {
        val name: String
        val nim: String
        val gender: Gender

        data class Valid(
            override val name: String,
            override val nim: String,
            override val gender: Gender,
        ) : Row

        data class Invalid(
            val nameRaw: String,
            val nimRaw: String,
            val genderRaw: String,
            val reason: String,
        ) : Row {
            override val name: String get() = nameRaw
            override val nim: String get() = nimRaw
            override val gender: Gender get() = Gender.IKHWAN
        }
    }

    data class Result(
        val fileName: String,
        val rows: List<Row>,
    ) {
        val valid: List<Row.Valid> get() = rows.filterIsInstance<Row.Valid>()
        val invalid: List<Row.Invalid> get() = rows.filterIsInstance<Row.Invalid>()
    }

    fun parse(fileName: String, bytes: ByteArray): Result {
        val normalized = fileName.lowercase()
        val rows = when {
            normalized.endsWith(".xlsx") -> parseXlsx(bytes)
            else -> parseCsv(bytes)
        }
        return Result(fileName, rows)
    }

    // --- CSV ---

    private fun parseCsv(bytes: ByteArray): List<Row> {
        val text = stripBom(bytes.toString(Charsets.UTF_8))
        val lines = text.lineSequence()
            .map { it.trim('\uFEFF', '\u0000') }
            .filter { it.isNotBlank() }
            .toList()
        if (lines.isEmpty()) return emptyList()

        val headerIndex = detectHeader(lines)
        val columns = if (headerIndex >= 0) {
            splitCsv(lines[headerIndex]).map { normalizeHeader(it) }
        } else {
            listOf("nama", "nim", "gender")
        }
        val nameCol = columns.indexOfFirst { it == "nama" }
        val nimCol = columns.indexOfFirst { it == "nim" }
        val genderCol = columns.indexOfFirst { it == "gender" }

        val dataStart = if (headerIndex >= 0) headerIndex + 1 else 0
        val seen = mutableSetOf<String>()
        return lines.drop(dataStart).mapIndexed { offset, line ->
            val cells = splitCsv(line)
            val name = cells.getOrNull(nameCol)?.trim().orEmpty()
            val nim = cells.getOrNull(nimCol)?.trim().orEmpty()
            val gender = cells.getOrNull(genderCol)?.trim().orEmpty()
            buildRow(name, nim, gender, seen, offset + dataStart + 1)
        }
    }

    private fun splitCsv(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                (c == ',' || c == ';') && !inQuotes -> {
                    result.add(current.toString())
                    current.setLength(0)
                }
                else -> current.append(c)
            }
            i++
        }
        result.add(current.toString())
        return result.map { it.trim() }
    }

    private fun detectHeader(lines: List<String>): Int {
        lines.forEachIndexed { index, line ->
            val cells = splitCsv(line).map { normalizeHeader(it) }
            if ("nim" in cells && ("nama" in cells || "gender" in cells)) return index
        }
        return -1
    }

    private fun normalizeHeader(raw: String): String = raw
        .trim()
        .removePrefix("\uFEFF")
        .lowercase()
        .replace(" ", "")
        .replace("_", "")
        .replace("-", "")

    private fun stripBom(text: String): String = text.removePrefix("\uFEFF")

    // --- XLSX (sheet pertama) ---

    private fun parseXlsx(bytes: ByteArray): List<Row> {
        val shared = readSharedStrings(bytes)
        val sheet = readFirstSheet(bytes)
        val rows = sheet.values.toMutableList()

        val headerIndex = rows.indexOfFirst { row ->
            val cells = row.map { normalizeHeader(it) }
            "nim" in cells && ("nama" in cells || "gender" in cells)
        }
        val columns = if (headerIndex >= 0) {
            rows.getOrNull(headerIndex).orEmpty().map { normalizeHeader(it) }
        } else {
            listOf("nama", "nim", "gender")
        }
        val nameCol = columns.indexOfFirst { it == "nama" }
        val nimCol = columns.indexOfFirst { it == "nim" }
        val genderCol = columns.indexOfFirst { it == "gender" }

        val dataStart = if (headerIndex >= 0) headerIndex + 1 else 0
        val seen = mutableSetOf<String>()
        val out = mutableListOf<Row>()
        for (index in dataStart until rows.size) {
            val cells = rows[index].map { resolveCell(it, shared) }
            val name = cells.getOrNull(nameCol)?.trim().orEmpty()
            val nim = cells.getOrNull(nimCol)?.trim().orEmpty()
            val gender = cells.getOrNull(genderCol)?.trim().orEmpty()
            out.add(buildRow(name, nim, gender, seen, index + 1))
        }
        return out
    }

    private fun resolveCell(value: String, shared: List<String>): String {
        if (value.startsWith("s:") || value.startsWith("str:")) {
            val idx = value.substringAfter(':').toIntOrNull()
            if (idx != null && idx in shared.indices) return shared[idx]
        }
        if (value.startsWith("n:")) {
            val numeric = value.substringAfter(':')
            val d = numeric.toDoubleOrNull()
            if (d != null) {
                return if (d == d.toLong().toDouble()) d.toLong().toString() else numeric
            }
            return numeric
        }
        return value
    }

    private class SheetData {
        val values = mutableListOf<MutableList<String>>()
        private var maxCol = 0

        fun ensure(row: Int, col: Int) {
            while (values.size <= row) {
                values.add(mutableListOf())
                maxCol = 0
            }
            while (values[row].size <= col) values[row].add("")
        }

        fun set(row: Int, col: Int, value: String) {
            ensure(row, col)
            values[row][col] = value
        }
    }

    private fun readFirstSheet(bytes: ByteArray): SheetData {
        val data = SheetData()
        var inSheet = false
        var inSheetData = false
        var ref = ""
        var row = 0
        var col = 0
        var cellType: String? = null
        var cellRef: String? = null
        var text = StringBuilder()

        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == "xl/worksheets/sheet1.xml") {
                    val parser = Xml.newPullParser()
                    parser.setInput(zip, null)
                    var event = parser.eventType
                    while (event != XmlPullParser.END_DOCUMENT) {
                        when (event) {
                            XmlPullParser.START_TAG -> when (parser.name) {
                                "sheetData" -> {
                                    inSheet = true
                                    inSheetData = true
                                }
                                "row" -> if (inSheetData) {
                                    row = parser.getAttributeValue(null, "r")?.toIntOrNull()?.minus(1) ?: row
                                }
                                "c" -> if (inSheetData) {
                                    cellRef = parser.getAttributeValue(null, "r")
                                    cellType = parser.getAttributeValue(null, "t")
                                    text = StringBuilder()
                                }
                                "v" -> if (inSheetData && cellRef != null) {
                                    text = StringBuilder()
                                }
                            }
                            XmlPullParser.TEXT -> if (inSheetData && cellRef != null) text.append(parser.text)
                            XmlPullParser.END_TAG -> when (parser.name) {
                                "c" -> {
                                    if (inSheetData && cellRef != null) {
                                        col = parseColumn(cellRef)
                                        data.set(row, col, "${cellType ?: ""}:$text")
                                    }
                                    cellRef = null
                                    cellType = null
                                }
                                "sheetData" -> inSheetData = false
                            }
                        }
                        event = parser.next()
                    }
                    break
                }
                zip.closeEntry()
            }
        }
        return data
    }

    private fun readSharedStrings(bytes: ByteArray): List<String> {
        val out = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == "xl/sharedStrings.xml") {
                    val parser = Xml.newPullParser()
                    parser.setInput(zip, null)
                    var event = parser.eventType
                    var inSi = false
                    var inT = false
                    val text = StringBuilder()
                    while (event != XmlPullParser.END_DOCUMENT) {
                        when (event) {
                            XmlPullParser.START_TAG -> when (parser.name) {
                                "si" -> {
                                    inSi = true
                                    text.setLength(0)
                                }
                                "t" -> if (inSi) inT = true
                            }
                            XmlPullParser.TEXT -> if (inSi && inT) text.append(parser.text)
                            XmlPullParser.END_TAG -> when (parser.name) {
                                "t" -> inT = false
                                "si" -> {
                                    out.add(text.toString())
                                    inSi = false
                                }
                            }
                        }
                        event = parser.next()
                    }
                    break
                }
                zip.closeEntry()
            }
        }
        return out
    }

    private fun parseColumn(ref: String): Int {
        var col = 0
        for (ch in ref) {
            if (!ch.isLetter()) break
            col = col * 26 + (ch.uppercaseChar() - 'A' + 1)
        }
        return (col - 1).coerceAtLeast(0)
    }

    // --- Validasi baris ---

    private fun buildRow(
        name: String,
        nim: String,
        genderRaw: String,
        seen: MutableSet<String>,
        lineNumber: Int,
    ): Row {
        val gender = mapGender(genderRaw)
        val reason = when {
            name.isBlank() && nim.isBlank() -> null
            name.isBlank() -> "baris $lineNumber: nama kosong"
            nim.isBlank() -> "baris $lineNumber: NIM kosong"
            nim in seen -> "baris $lineNumber: NIM $nim ganda di dalam file"
            gender == null -> "baris $lineNumber: gender \"$genderRaw\" tidak dikenal"
            else -> null
        }
        if (reason != null) {
            return Row.Invalid(name, nim, genderRaw, reason)
        }
        seen.add(nim)
        return Row.Valid(name, nim, gender!!)
    }

    fun mapGender(raw: String): Gender? = when (raw.trim().lowercase()) {
        "l", "laki-laki", "laki", "laki laki", "ikhwan", "pria", "laki2", "laki-laki" -> Gender.IKHWAN
        "p", "perempuan", "wanita", "akhwat", "putri", "cewek" -> Gender.AKHWAT
        else -> null
    }
}
