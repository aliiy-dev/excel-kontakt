package uz.excelkontakt.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TableShapeTest {

    @Test
    fun `odam ismi tanildi`() {
        assertTrue(TableShape.looksLikePersonName("Karimov Alisher"))
        assertTrue(TableShape.looksLikePersonName("Karimov Alisher Akmalovich"))
        assertTrue(TableShape.looksLikePersonName("Olim"))
        assertTrue(TableShape.looksLikePersonName("Юсупова Дилноза"))
    }

    /**
     * Ism ustunida raqam ham uchraydi ("2-smena", sinov yorliqlari).
     * Ilgari har qanday raqam ustunni butunlay rad etardi.
     */
    @Test
    fun `ichida raqam bor yozuv ham ism ustuni bo'la oladi`() {
        assertTrue(TableShape.looksLikePersonName("Karimov Alisher 2-smena"))
        assertTrue(TableShape.looksLikePersonName("sinov 1 -a"))
        assertTrue(TableShape.looksLikePersonName("sinov-2 a"))
        assertTrue(TableShape.looksLikePersonName("sinov 3-b"))
    }

    /** Lekin raqam ustun bo'lgan kataklar baribir rad etiladi. */
    @Test
    fun `summa sana va manzil bo'lagi ism emas`() {
        assertFalse(TableShape.looksLikePersonName("58 850 000"))
        assertFalse(TableShape.looksLikePersonName("12000000"))
        assertFalse(TableShape.looksLikePersonName("2026-07-21"))
        assertFalse(TableShape.looksLikePersonName("45-uy"))
        assertFalse(TableShape.looksLikePersonName("+998901234567"))
    }

    @Test
    fun `juda qisqa juda uzun va ko'p so'zli matn ism emas`() {
        assertFalse(TableShape.looksLikePersonName("A"))
        assertFalse(TableShape.looksLikePersonName(""))
        assertFalse(TableShape.looksLikePersonName("Andijon shahar Bobur ko'chasi 45-uy"))  // 5 so'z
        assertFalse(TableShape.looksLikePersonName("x".repeat(61)))
    }

    @Test
    fun `takrorlanuvchi holat ustuni ism ustuni deb tanlanmaydi`() {
        val rows = listOf(
            listOf("Ism", "Telefon", "Holat"),
            listOf("Aliyev Bekzod", "+998901112233", "To'lov kutilmoqda"),
            listOf("Karimov Sanjar", "+998912223344", "To'lov kutilmoqda"),
            listOf("Yusupov Otabek", "+998935556677", "To'lov kutilmoqda"),
        )
        val phoneCol = TableShape.phoneColumn(rows, "998")
        assertEquals(1, phoneCol)
        assertEquals(0, TableShape.nameColumn(rows, phoneCol))
    }

    /**
     * Regressiya (haqiqiy mijoz faylida topilgan): "Kontrakt № 10519" ustuni ham
     * ismlar kabi HAMMASI HAR XIL, shuning uchun u ism ustunidan yuqori ball to'plab
     * uni yutib ketgan va kontaktlar "Kontrakt № ..." nomi bilan qo'shilgan edi.
     */
    @Test
    fun `Kontrakt raqami ustuni ism ustuni deb tanlanmaydi`() {
        val rows = listOf(
            listOf("Mirvakulov Bezod",    "+998901112233", "Kontrakt № 10519"),
            listOf("Ismailova Zera",      "+998911013399", "Kontrakt № 10531"),
            listOf("Sagdullayev Xurshid", "+998994784412", "Kontrakt № 316"),
            listOf("Maxamadaminov Bobur", "+998948989898", "Kontrakt № 1169"),
            listOf("Madraimova Malika",   "+998911902670", "Kontrakt № 310"),
            listOf("Daminov Baxrom",      "+998977458187", "Kontrakt № 311"),
        )
        val phoneCol = TableShape.phoneColumn(rows, "998")
        assertEquals(1, phoneCol)
        assertEquals(0, TableShape.nameColumn(rows, phoneCol))
    }

    /** Yorliq so'zi ro'yxatda bo'lmasa ham, matn qismi o'zgarmasligi bo'yicha topiladi. */
    @Test
    fun `notanish ID ustuni ham ism deb olinmaydi`() {
        val rows = listOf(
            listOf("Mirvakulov Bezod",    "+998901112233", "Buyurtma 10519"),
            listOf("Ismailova Zera",      "+998911013399", "Buyurtma 10531"),
            listOf("Sagdullayev Xurshid", "+998994784412", "Buyurtma 316"),
            listOf("Maxamadaminov Bobur", "+998948989898", "Buyurtma 1169"),
            listOf("Madraimova Malika",   "+998911902670", "Buyurtma 310"),
            listOf("Daminov Baxrom",      "+998977458187", "Buyurtma 311"),
        )
        val phoneCol = TableShape.phoneColumn(rows, "998")
        assertEquals(0, TableShape.nameColumn(rows, phoneCol))
    }

    @Test
    fun `Kontrakt yozuvi ism sifatida qabul qilinmaydi`() {
        assertFalse(TableShape.looksLikePersonName("Kontrakt № 10519"))
        assertFalse(TableShape.looksLikePersonName("Shartnoma 445"))
        assertTrue(TableShape.looksLikePersonName("Mirvakulov Bezod"))
    }

    @Test
    fun `ko'p takrorlangan qiymatlar aniqlanadi`() {
        val rows = listOf(
            listOf("Aliyev Bekzod", "To'lov kutilmoqda"),
            listOf("Karimov Sanjar", "To'lov kutilmoqda"),
            listOf("Yusupov Otabek", "To'lov kutilmoqda"),
            listOf("Sobirov Jasur", "Bajarildi"),
        )
        val repeated = TableShape.repeatedValues(rows)
        assertTrue("To'lov kutilmoqda" in repeated)      // 3 marta
        assertFalse("Bajarildi" in repeated)             // 1 marta
        assertFalse("Aliyev Bekzod" in repeated)         // ismlar takrorlanmaydi
    }

    @Test
    fun `raqamli yorliqlar ham ism ustuni sifatida tanlanadi`() {
        val rows = listOf(
            listOf("Ism", "Telefon", "Holat"),
            listOf("sinov 1 -a", "+998901112233", "To'lov kutilmoqda"),
            listOf("sinov-2 a", "+998912223344", "To'lov kutilmoqda"),
            listOf("sinov 3-b", "+998935556677", "To'lov kutilmoqda"),
        )
        val phoneCol = TableShape.phoneColumn(rows, "998")
        assertEquals(0, TableShape.nameColumn(rows, phoneCol))
    }
}
