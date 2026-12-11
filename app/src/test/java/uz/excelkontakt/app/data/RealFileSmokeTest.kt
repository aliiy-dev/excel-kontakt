package uz.excelkontakt.app.data

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Haqiqiy Excel fayl bilan tekshirish.
 *
 * Ishlatish: `test-fayllar/` papkasiga istalgan `.xlsx` yoki `.csv` faylni qo'ying va
 * `gradlew test` ni ishga tushiring. Natija konsolda sanoq ko'rinishida chiqadi.
 *
 * Papka bo'sh bo'lsa test o'tkazib yuboriladi - shuning uchun u hech qachon
 * "qizil" bo'lmaydi. Papka `.gitignore` da: shaxsiy ma'lumot git'ga tushmaydi.
 * Test faqat SANOQ chiqaradi, ism yoki raqamni chop etmaydi.
 */
class RealFileSmokeTest {

    @Test
    fun `test-fayllar papkasidagi haqiqiy fayllar o'qiladi`() {
        // app/build/... dan loyiha ildiziga chiqamiz
        val roots = listOf(File("test-fayllar"), File("../test-fayllar"))
        val dir = roots.firstOrNull { it.isDirectory }
        if (dir == null) {
            println("[smoke] test-fayllar/ papkasi yo'q - o'tkazib yuborildi")
            return
        }

        val files = dir.listFiles { f ->
            f.isFile && (f.extension.equals("xlsx", true) || f.extension.equals("csv", true))
        }.orEmpty()

        if (files.isEmpty()) {
            println("[smoke] test-fayllar/ bo'sh - o'tkazib yuborildi")
            return
        }

        for (file in files) {
            val result = file.inputStream().use { XlsxReader.read(it) }
            val named = result.contacts.count { it.name.isNotBlank() }
            val distinct = result.contacts.map { it.name }.filter { it.isNotBlank() }.distinct().size
            println(
                "[smoke] ${file.name}: " +
                    "${result.rowCount} qator, ${result.sheetCount} varaq -> " +
                    "${result.contacts.size} raqam ($named tasida ism bor, " +
                    "$distinct tasi takrorlanmas), " +
                    "${result.noPhoneNames.size} qatorda raqam yo'q"
            )
            assertTrue(
                "${file.name} dan birorta raqam topilmadi - parserni tekshirish kerak",
                result.contacts.isNotEmpty()
            )
            // Ismlar ko'p takrorlansa - demak ism o'rniga "Holat"/kategoriya
            // ustuni olingan. Odamlarning ismi deyarli hammasi har xil bo'ladi.
            if (named > 10) {
                assertTrue(
                    "${file.name}: $named ismdan faqat $distinct tasi har xil - " +
                        "ism o'rniga kategoriya ustuni olingan bo'lishi mumkin",
                    distinct >= named / 2
                )

                // "Hammasi har xil" YETARLI EMAS: "Kontrakt № 10519" ham har xil bo'ladi.
                // Shuning uchun ikkita qo'shimcha tekshiruv:
                //  1) ism yorliq so'zini o'z ichiga olmasligi kerak
                val labelLike = result.contacts.count { PhoneDetect.looksLikeLabel(it.name) }
                assertTrue(
                    "${file.name}: $named ismdan $labelLike tasi yorliqqa o'xshaydi " +
                        "(masalan 'Kontrakt № 123') - ism o'rniga ID ustuni olingan",
                    labelLike <= named / 10
                )

                //  2) ismning MATN qismi har xil bo'lishi kerak. ID ustunida faqat
                //     raqam o'zgaradi, matn qismi ("kontrakt") o'zgarmaydi.
                val letterForms = result.contacts
                    .map { c -> c.name.filter { it.isLetter() }.lowercase() }
                    .filter { it.isNotEmpty() }
                val distinctForms = letterForms.distinct().size
                println("[smoke]   ismlarning matn qismi: $distinctForms xil / ${letterForms.size}")
                assertTrue(
                    "${file.name}: ${letterForms.size} ismdan matn qismi faqat " +
                        "$distinctForms xil - bu ID ustuniga xos",
                    distinctForms >= letterForms.size / 2
                )
            }
        }
    }
}
