package uz.excelkontakt.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Sinov fayllari shu yerda xotirada yasaladi - loyihaga binar fayl qo'shilmaydi
 * va shaxsiy ma'lumot ishlatilmaydi.
 */
class XlsxReaderTest {

    // ---------- yordamchi: xotirada .xlsx yasash ----------

    private fun sharedStringsXml(items: List<String>): String =
        """<?xml version="1.0" encoding="UTF-8"?><sst count="${items.size}">""" +
            items.joinToString("") { "<si><t>${it.replace("&", "&amp;").replace("<", "&lt;")}</t></si>" } +
            "</sst>"

    /** cell = "ref|type|value", masalan "A1|s|0" yoki "C1||998901234567" */
    private fun sheetXml(rows: List<List<String>>): String {
        val body = rows.mapIndexed { rowIdx, cells ->
            val cs = cells.joinToString("") { spec ->
                val (ref, type, value) = spec.split("|", limit = 3)
                val t = if (type.isEmpty()) "" else """ t="$type""""
                if (type == "inlineStr") """<c r="$ref"$t><is><t>$value</t></is></c>"""
                else """<c r="$ref"$t><v>$value</v></c>"""
            }
            """<row r="${rowIdx + 1}">$cs</row>"""
        }.joinToString("")
        return """<?xml version="1.0" encoding="UTF-8"?><worksheet><sheetData>$body</sheetData></worksheet>"""
    }

    private fun xlsxBytes(shared: List<String>, sheets: List<String>): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zip ->
            zip.putNextEntry(ZipEntry("xl/sharedStrings.xml"))
            zip.write(sharedStringsXml(shared).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            sheets.forEachIndexed { i, xml ->
                zip.putNextEntry(ZipEntry("xl/worksheets/sheet${i + 1}.xml"))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return bos.toByteArray()
    }

    private fun read(bytes: ByteArray) = XlsxReader.read(ByteArrayInputStream(bytes))

    // ---------- testlar ----------

    @Test
    fun `oddiy xlsx o'qiladi - ism va raqam juftlanadi`() {
        val bytes = xlsxBytes(
            shared = listOf("Karimov Alisher", "Toshmatov Bobur"),
            sheets = listOf(
                sheetXml(
                    listOf(
                        listOf("A1|s|0", "B1||998901234567"),
                        listOf("A2|s|1", "B2||998931112233"),
                    )
                )
            )
        )
        val r = read(bytes)
        assertEquals(2, r.contacts.size)
        assertEquals("Karimov Alisher", r.contacts[0].name)
        assertEquals("+998901234567", r.contacts[0].phone)
        assertEquals("Toshmatov Bobur", r.contacts[1].name)
        assertEquals("+998931112233", r.contacts[1].phone)
    }

    @Test
    fun `ustun tartibi muhim emas - raqam qayerda bo'lsa ham topiladi`() {
        val bytes = xlsxBytes(
            shared = listOf("Karimov Alisher", "Andijon shahar"),
            sheets = listOf(
                // raqam D ustunda, ism B ustunda
                sheetXml(listOf(listOf("A1||1", "B1|s|0", "C1|s|1", "D1||901234567")))
            )
        )
        val r = read(bytes)
        assertEquals(1, r.contacts.size)
        assertEquals("+998901234567", r.contacts[0].phone)
        assertEquals("Karimov Alisher", r.contacts[0].name)
    }

    /** Bo'sh kataklar tashlab ketilganda ustunlar surilib ketmasligi kerak. */
    @Test
    fun `bo'sh kataklar ustun o'rnini buzmaydi`() {
        val bytes = xlsxBytes(
            shared = listOf("Karimov Alisher"),
            sheets = listOf(
                // B va C yo'q, to'g'ridan-to'g'ri D
                sheetXml(listOf(listOf("A1|s|0", "D1||901234567")))
            )
        )
        val r = read(bytes)
        assertEquals(1, r.contacts.size)
        assertEquals("Karimov Alisher", r.contacts[0].name)
    }

    @Test
    fun `inline matn ham o'qiladi`() {
        val bytes = xlsxBytes(
            shared = emptyList(),
            sheets = listOf(
                sheetXml(listOf(listOf("A1|inlineStr|Sobirov Jasur", "B1||901234567")))
            )
        )
        val r = read(bytes)
        assertEquals(1, r.contacts.size)
        assertEquals("Sobirov Jasur", r.contacts[0].name)
    }

    @Test
    fun `bir nechta varaq birlashtiriladi`() {
        val bytes = xlsxBytes(
            shared = listOf("Karimov Alisher", "Toshmatov Bobur"),
            sheets = listOf(
                sheetXml(listOf(listOf("A1|s|0", "B1||901234567"))),
                sheetXml(listOf(listOf("A1|s|1", "B1||931112233"))),
            )
        )
        val r = read(bytes)
        assertEquals(2, r.sheetCount)
        assertEquals(2, r.contacts.size)
    }

    @Test
    fun `takrorlangan raqam bir marta olinadi`() {
        val bytes = xlsxBytes(
            shared = listOf("Karimov Alisher", "Karimov A"),
            sheets = listOf(
                sheetXml(
                    listOf(
                        listOf("A1|s|0", "B1||998901234567"),
                        listOf("A2|s|1", "B2||901234567"), // ayni raqam, boshqa format
                    )
                )
            )
        )
        val r = read(bytes)
        assertEquals(1, r.contacts.size)
    }

    @Test
    fun `raqamsiz qatorlar alohida ro'yxatga tushadi`() {
        val bytes = xlsxBytes(
            shared = listOf("Karimov Alisher", "Yo'ldoshev Sanjar"),
            sheets = listOf(
                sheetXml(
                    listOf(
                        listOf("A1|s|0", "B1||901234567"),
                        listOf("A2|s|1", "B2||58850000"), // qarz summasi, telefon emas
                    )
                )
            )
        )
        val r = read(bytes)
        assertEquals(1, r.contacts.size)
        assertEquals(listOf("Yo'ldoshev Sanjar"), r.noPhoneNames)
    }

    /**
     * Regressiya: haqiqiy faylda topilgan xato. "Holat" ustunidagi matn
     * ism-familiyadan UZUNROQ, shuning uchun "eng uzun matn = ism" qoidasi
     * 103 kontaktdan 44 tasiga "Kontaktga qo'shildi" deb nom bergan edi.
     */
    @Test
    fun `uzun holat ustuni ism o'rnini egallamaydi`() {
        val bytes = xlsxBytes(
            shared = listOf(
                "№", "Ism familiya", "Telefon raqami", "Holat",   // 0..3 sarlavha
                "Karimov Alisher", "Toshmatov Bobur", "Rahimov Sardor", // 4..6 ismlar
                "Kontaktga qo'shildi",                            // 7 - ismdan uzun, takrorlanadi
            ),
            sheets = listOf(
                sheetXml(
                    listOf(
                        listOf("A1|s|0", "B1|s|1", "C1|s|2", "D1|s|3"),
                        listOf("A2||1", "B2|s|4", "C2||901234567", "D2|s|7"),
                        listOf("A3||2", "B3|s|5", "C3||931112233", "D3|s|7"),
                        listOf("A4||3", "B4|s|6", "C4||941112233", "D4|s|7"),
                    )
                )
            )
        )
        val r = read(bytes)
        assertEquals(3, r.contacts.size)
        assertEquals(
            listOf("Karimov Alisher", "Toshmatov Bobur", "Rahimov Sardor"),
            r.contacts.map { it.name }
        )
        // sarlavha qatori kontakt ham, "raqamsiz qator" ham bo'lmasligi kerak
        assertEquals(emptyList<String>(), r.noPhoneNames)
        assertEquals(3, r.rowCount)
    }

    /**
     * Regressiya: sarlavha tekshiruvi faqat varaqning BIRINCHI qatoriga tegishli.
     * Aks holda izohida "raqami yo'q" deb yozilgan oddiy qator ham sarlavha deb
     * tashlanardi va foydalanuvchi uni ko'rmay qolardi.
     */
    @Test
    fun `ichida raqam so'zi bor izoh qatori sarlavha deb tashlanmaydi`() {
        val bytes = xlsxBytes(
            shared = listOf(
                "Ism familiya", "Telefon raqami",       // 0,1 - haqiqiy sarlavha
                "Karimov Alisher", "Toshmatov Bobur",   // 2,3 - ismlar
                "Raqami yo'q / xato yozilgan",          // 4 - izoh, sarlavha EMAS
            ),
            sheets = listOf(
                sheetXml(
                    listOf(
                        listOf("A1|s|0", "B1|s|1"),
                        listOf("A2|s|2", "B2||901234567"),
                        listOf("A3|s|3", "B3|s|4"),
                    )
                )
            )
        )
        val r = read(bytes)
        assertEquals(1, r.contacts.size)
        assertEquals("Karimov Alisher", r.contacts[0].name)
        assertEquals(listOf("Toshmatov Bobur"), r.noPhoneNames)
    }

    @Test
    fun `uzun manzil ustuni ham ism o'rnini egallamaydi`() {
        val bytes = xlsxBytes(
            shared = listOf(
                "Karimov Alisher", "Toshmatov Bobur",
                "Andijon shahar Bobur ko'chasi", "Andijon shahar Navoiy ko'chasi",
            ),
            sheets = listOf(
                sheetXml(
                    listOf(
                        listOf("A1|s|0", "B1||901234567", "C1|s|2"),
                        listOf("A2|s|1", "B2||931112233", "C2|s|3"),
                    )
                )
            )
        )
        val r = read(bytes)
        assertEquals(listOf("Karimov Alisher", "Toshmatov Bobur"), r.contacts.map { it.name })
    }

    @Test
    fun `eski xls formati aniq xabar bilan rad etiladi`() {
        // OLE2 sehrli baytlari - eski .xls fayl boshlanishi
        val ole2 = byteArrayOf(
            0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(),
            0xA1.toByte(), 0xB1.toByte(), 0x1A, 0xE1.toByte()
        )
        try {
            read(ole2)
            fail("ExcelFormatException kutilgan edi")
        } catch (e: ExcelFormatException) {
            assertTrue(e.message!!.contains(".xls"))
            assertTrue(e.message!!.contains("xlsx"))
        }
    }

    // ---------- CSV ----------

    @Test
    fun `nuqtali vergul bilan ajratilgan CSV o'qiladi`() {
        val csv = "Ism;Telefon;Summa\nKarimov Alisher;901234567;58 850 000\nToshmatov Bobur;931112233;12 000 000\n"
        val r = XlsxReader.read(ByteArrayInputStream(csv.toByteArray(Charsets.UTF_8)))
        assertEquals(2, r.contacts.size)
        assertEquals("Karimov Alisher", r.contacts[0].name)
        assertEquals("+998901234567", r.contacts[0].phone)
    }

    @Test
    fun `qo'shtirnoq ichidagi vergul maydonni bo'lmaydi`() {
        val csv = "\"Karimov Alisher, Andijon\",901234567\n"
        val r = XlsxReader.read(ByteArrayInputStream(csv.toByteArray(Charsets.UTF_8)))
        assertEquals(1, r.contacts.size)
        assertEquals("Karimov Alisher, Andijon", r.contacts[0].name)
    }
}
