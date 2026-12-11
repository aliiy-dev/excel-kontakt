package uz.excelkontakt.app.data

import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.SAXParserFactory

data class Contact(
    val phone: String,
    val name: String,
)

data class ParseResult(
    val contacts: List<Contact>,
    /** Ismi bor, lekin raqami topilmagan qatorlar - foydalanuvchiga ko'rsatiladi */
    val noPhoneNames: List<String>,
    val sheetCount: Int,
    val rowCount: Int,
)

class ExcelFormatException(message: String) : Exception(message)

/**
 * `.xlsx` va `.csv` fayllarni o'qiydi.
 *
 * Apache POI ishlatilmaydi (Android uchun juda og'ir). `.xlsx` - bu ZIP arxiv
 * ichidagi XML fayllar, shuning uchun `ZipInputStream` + `SAXParser` yetarli.
 *
 * `javax.xml.parsers.SAXParser` ham Android'da, ham oddiy kompyuterda bor ->
 * bu fayl telefon-siz, `gradlew test` bilan sinaladi.
 */
object XlsxReader {

    /**
     * Varaqlar alohida saqlanadi, chunki sarlavha qatorini aniqlash uchun
     * har bir varaqning BIRINCHI qatori qayerdaligini bilish kerak.
     */
    private class Sheets(val perSheet: List<List<List<String?>>>) {
        val rows: List<List<String?>> get() = perSheet.flatten()
        val sheetCount: Int get() = perSheet.size
    }

    fun read(
        input: InputStream,
        countryCode: String = PhoneDetect.DEFAULT_COUNTRY_CODE,
    ): ParseResult {
        val buf = input.buffered(64 * 1024)
        buf.mark(8)
        val head = ByteArray(4)
        val n = buf.read(head)
        buf.reset()

        val isZip = n >= 2 && head[0] == 0x50.toByte() && head[1] == 0x4B.toByte()
        val isOle2 = n >= 4 && head[0] == 0xD0.toByte() && head[1] == 0xCF.toByte()

        if (isOle2) throw ExcelFormatException(
            "Bu eski Excel formati (.xls).\n\n" +
                "Kompyuterda Excel'da faylni oching → \"Save As\" → " +
                "\"Excel Workbook (*.xlsx)\" qilib saqlang, so'ng qayta urinib ko'ring."
        )

        val sheets = if (isZip) readXlsx(buf) else readCsv(buf)
        return buildResult(sheets, countryCode)
    }

    // ---------- .xlsx (ZIP + XML) ----------

    private fun readXlsx(input: InputStream): Sheets {
        var sharedBytes: ByteArray? = null
        val sheetBytes = HashMap<String, ByteArray>()

        ZipInputStream(input).use { zin ->
            while (true) {
                val entry = zin.nextEntry ?: break
                val name = entry.name
                when {
                    name == "xl/sharedStrings.xml" -> sharedBytes = zin.readBytes()
                    name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") ->
                        sheetBytes[name] = zin.readBytes()
                }
                zin.closeEntry()
            }
        }

        if (sheetBytes.isEmpty()) throw ExcelFormatException(
            "Fayl ichidan Excel varag'i topilmadi. Fayl buzilgan bo'lishi mumkin."
        )

        val shared = sharedBytes?.let { parseSharedStrings(it) } ?: emptyList()

        // sheet1, sheet2, sheet10 ... to'g'ri tartibda (matn bo'yicha emas, raqam bo'yicha)
        val ordered = sheetBytes.keys.sortedBy { key ->
            Regex("sheet(\\d+)\\.xml$").find(key)?.groupValues?.get(1)?.toIntOrNull() ?: Int.MAX_VALUE
        }

        return Sheets(ordered.map { parseSheet(sheetBytes.getValue(it), shared) })
    }

    private fun sax(bytes: ByteArray, handler: DefaultHandler) {
        val factory = SAXParserFactory.newInstance()
        factory.isNamespaceAware = false
        factory.newSAXParser().parse(ByteArrayInputStream(bytes), handler)
    }

    /** `x:row` -> `row` (namespace prefiksini olib tashlaydi) */
    private fun tag(qName: String): String = qName.substringAfterLast(':')

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        var inSi = false
        var inT = false
        // <rPh> - yapon fonetik matni, ism emas: uni o'tkazib yuboramiz
        var inRPh = false

        sax(bytes, object : DefaultHandler() {
            override fun startElement(uri: String?, ln: String?, qName: String, at: Attributes) {
                when (tag(qName)) {
                    "si" -> { inSi = true; sb.setLength(0) }
                    "rPh" -> inRPh = true
                    "t" -> inT = true
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inSi && inT && !inRPh) sb.appendRange(ch, start, start + length)
            }

            override fun endElement(uri: String?, ln: String?, qName: String) {
                when (tag(qName)) {
                    "t" -> inT = false
                    "rPh" -> inRPh = false
                    "si" -> { out.add(sb.toString()); inSi = false }
                }
            }
        })
        return out
    }

    private fun parseSheet(bytes: ByteArray, shared: List<String>): List<List<String?>> {
        val rows = ArrayList<List<String?>>()
        var row: ArrayList<String?>? = null
        var colIndex = 0
        var cellType: String? = null
        var capturing = false
        val value = StringBuilder()

        sax(bytes, object : DefaultHandler() {
            override fun startElement(uri: String?, ln: String?, qName: String, at: Attributes) {
                when (tag(qName)) {
                    "row" -> row = ArrayList()
                    "c" -> {
                        cellType = at.getValue("t")
                        colIndex = columnIndex(at.getValue("r"), row?.size ?: 0)
                        value.setLength(0)
                    }
                    // <v>123</v> yoki <is><t>matn</t></is>
                    "v", "t" -> capturing = true
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (capturing) value.appendRange(ch, start, start + length)
            }

            override fun endElement(uri: String?, ln: String?, qName: String) {
                when (tag(qName)) {
                    "v", "t" -> capturing = false
                    "c" -> {
                        val raw = value.toString()
                        val resolved = when {
                            raw.isEmpty() -> null
                            cellType == "s" -> raw.toIntOrNull()?.let { shared.getOrNull(it) }
                            else -> raw
                        }
                        row?.let { r ->
                            while (r.size < colIndex) r.add(null)
                            if (r.size == colIndex) r.add(resolved) else r[colIndex] = resolved
                        }
                    }
                    "row" -> { row?.let { rows.add(it) }; row = null }
                }
            }
        })
        return rows
    }

    /** `"B3"` -> 1, `"AA7"` -> 26. Ref bo'lmasa joriy o'rin ishlatiladi. */
    private fun columnIndex(ref: String?, fallback: Int): Int {
        if (ref.isNullOrEmpty()) return fallback
        var idx = 0
        var seen = false
        for (c in ref) {
            val up = c.uppercaseChar()
            if (up < 'A' || up > 'Z') break
            idx = idx * 26 + (up - 'A' + 1)
            seen = true
        }
        return if (seen) idx - 1 else fallback
    }

    // ---------- .csv ----------

    private fun readCsv(input: InputStream): Sheets {
        val text = decodeText(input.readBytes())
        val delimiter = detectDelimiter(text)
        return Sheets(listOf(parseCsv(text, delimiter)))
    }

    private fun decodeText(bytes: ByteArray): String {
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()
        ) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        val utf8 = String(bytes, Charsets.UTF_8)
        // UTF-8 bo'lmasa almashtirish belgisi chiqadi -> Excel'ning ruscha CSV kodlashi
        if (utf8.contains('�')) {
            return try {
                String(bytes, charset("windows-1251"))
            } catch (e: Exception) {
                utf8
            }
        }
        return utf8
    }

    private fun detectDelimiter(text: String): Char {
        val line = text.lineSequence().firstOrNull { it.isNotBlank() } ?: return ','
        val counts = listOf(';', '\t', ',').map { d -> d to line.count { it == d } }
        return counts.maxByOrNull { it.second }?.takeIf { it.second > 0 }?.first ?: ','
    }

    private fun parseCsv(text: String, delimiter: Char): List<List<String?>> {
        val rows = ArrayList<List<String?>>()
        var row = ArrayList<String?>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0

        fun endField() {
            row.add(field.toString().trim().ifEmpty { null })
            field.setLength(0)
        }

        fun endRow() {
            endField()
            rows.add(row)
            row = ArrayList()
        }

        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes && c == '"' && i + 1 < text.length && text[i + 1] == '"' -> {
                    field.append('"'); i++
                }
                c == '"' -> inQuotes = !inQuotes
                !inQuotes && c == delimiter -> endField()
                !inQuotes && c == '\r' -> { /* e'tiborsiz - \n bilan hal qilinadi */ }
                !inQuotes && c == '\n' -> endRow()
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }

    // ---------- qatorlardan kontakt yasash ----------

    private fun buildResult(sheets: Sheets, countryCode: String): ParseResult {
        val contacts = ArrayList<Contact>()
        val noPhone = ArrayList<String>()
        val seen = HashSet<String>()
        var rowCount = 0

        // Ism ustunini butun jadval bo'yicha BIR MARTA aniqlaymiz.
        // Qator bo'yicha "eng uzun matn" usuli "Holat"/"Izoh" ustuni bo'lganda adashadi.
        val phoneColumn = TableShape.phoneColumn(sheets.rows, countryCode)
        val nameColumn = TableShape.nameColumn(sheets.rows, phoneColumn)
        // Ism ustuni topilmasa eski usulga qaytamiz - o'shanda holat/kategoriya
        // matnlari ism deb olinib ketmasligi uchun himoya
        val repeated = if (nameColumn < 0) TableShape.repeatedValues(sheets.rows) else emptySet()

        for (sheet in sheets.perSheet) {
            var headerChecked = false
            for (row in sheet) {
                if (row.all { it.isNullOrBlank() }) continue
                // Sarlavha faqat varaqning BIRINCHI to'la qatori bo'lishi mumkin.
                // Aks holda ichida "raqam"/"telefon" so'zi bor oddiy izoh qatorlari
                // ham sarlavha deb tashlab yuborilardi.
                if (!headerChecked) {
                    headerChecked = true
                    if (TableShape.looksLikeHeaderRow(row, countryCode)) continue
                }
                rowCount++

                // Qatordagi BIRINCHI telefonga o'xshash katak - ustun tartibi muhim emas
                var phone: String? = null
                var phoneIndex = -1
                for ((i, cell) in row.withIndex()) {
                    val p = PhoneDetect.detectPhone(cell, countryCode)
                    if (p != null) { phone = p; phoneIndex = i; break }
                }

                val name = nameFromColumn(row, nameColumn, phoneIndex, countryCode)
                    ?: PhoneDetect.detectName(row, phoneIndex, repeated)

                if (phone != null) {
                    if (seen.add(PhoneDetect.dedupeKey(phone))) {
                        contacts.add(Contact(phone, name))
                    }
                } else if (name.isNotEmpty()) {
                    noPhone.add(name)
                }
            }
        }

        return ParseResult(contacts, noPhone, sheets.sheetCount, rowCount)
    }

    /**
     * Aniqlangan ism ustunidan qiymat. Ustun topilmagan bo'lsa yoki shu qatorda
     * bo'sh/telefon bo'lsa null qaytaradi - chaqiruvchi eski usulga qaytadi.
     */
    private fun nameFromColumn(
        row: List<String?>,
        nameColumn: Int,
        phoneIndex: Int,
        countryCode: String,
    ): String? {
        if (nameColumn < 0 || nameColumn == phoneIndex) return null
        val value = row.getOrNull(nameColumn)?.trim()
        if (value.isNullOrEmpty()) return null
        if (PhoneDetect.detectPhone(value, countryCode) != null) return null
        return value
    }
}
