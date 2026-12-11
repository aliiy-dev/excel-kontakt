package uz.excelkontakt.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneDetectTest {

    @Test
    fun `to'liq 998 raqami tanildi`() {
        assertEquals("+998901234567", PhoneDetect.detectPhone("+998901234567"))
        assertEquals("+998901234567", PhoneDetect.detectPhone("998901234567"))
        assertEquals("+998901234567", PhoneDetect.detectPhone("998 90 123 45 67"))
        assertEquals("+998901234567", PhoneDetect.detectPhone("+998 (90) 123-45-67"))
    }

    @Test
    fun `kodsiz 9 xonali mobil raqamga kod qo'shiladi`() {
        assertEquals("+998901234567", PhoneDetect.detectPhone("901234567"))
        assertEquals("+998901234567", PhoneDetect.detectPhone("90-123-45-67"))
        assertEquals("+998931234567", PhoneDetect.detectPhone("93 123 45 67"))
    }

    @Test
    fun `xalqaro 00 prefiksi olib tashlanadi`() {
        assertEquals("+998901234567", PhoneDetect.detectPhone("00998901234567"))
    }

    /** Bu eng muhim test: mijoz ro'yxatlarida qarz summasi ustuni bor. */
    @Test
    fun `qarz summasi telefon deb qabul qilinmaydi`() {
        assertNull(PhoneDetect.detectPhone("58 850 000"))
        assertNull(PhoneDetect.detectPhone("58850000"))
        assertNull(PhoneDetect.detectPhone("12 000 000"))
        assertNull(PhoneDetect.detectPhone("1500000"))
        assertNull(PhoneDetect.detectPhone("450000"))
    }

    @Test
    fun `bo'sh va noto'g'ri qiymatlar null qaytaradi`() {
        assertNull(PhoneDetect.detectPhone(null))
        assertNull(PhoneDetect.detectPhone(""))
        assertNull(PhoneDetect.detectPhone("   "))
        assertNull(PhoneDetect.detectPhone("Alisher Karimov"))
        assertNull(PhoneDetect.detectPhone("12345"))
        assertNull(PhoneDetect.detectPhone("801234567")) // 9 xonali, lekin 9 bilan boshlanmaydi
    }

    /** Excel raqamli katakni matnga aylantirganda shu ko'rinishlar chiqadi. */
    @Test
    fun `Excel raqam formatlari tozalanadi`() {
        assertEquals("+998901234567", PhoneDetect.detectPhone("9.98901234567E11"))
        assertEquals("+998901234567", PhoneDetect.detectPhone("998901234567.0"))
        assertEquals("+998901234567", PhoneDetect.detectPhone("901234567.00"))
    }

    @Test
    fun `ism qatordan topiladi va telefon katagi hisobga olinmaydi`() {
        val row = listOf("1", "Karimov Alisher Akmalovich", "+998901234567", "58 850 000")
        assertEquals("Karimov Alisher Akmalovich", PhoneDetect.detectName(row, 2))
    }

    @Test
    fun `sarlavha so'zlari ism deb olinmaydi`() {
        val row = listOf("Telefon raqami", "Qarz summasi", "+998901234567")
        assertEquals("", PhoneDetect.detectName(row, 2))
    }

    /**
     * Regressiya: sarlavha so'zlari ro'yxati qism-satr sifatida qidiriladi.
     * Unga `jami`, `sana`, `raqam` kabi so'zlar qo'shilsa, ichida shu harflar
     * bor ODAM ISMLARI ham tashlab yuborilardi. Shu takrorlanmasin.
     */
    @Test
    fun `sarlavha so'ziga o'xshash ismlar saqlanib qoladi`() {
        val names = listOf(
            "Jamila Karimova",      // ichida "jami"
            "Sanayev Bobur",        // ichida "sana"
            "Raqamov Sherzod",      // ichida "raqam"
            "Nomozov Aziz",         // ichida "nomo"
            "Manzila Yusupova",     // ichida "manzil"
            "Mijozov Rustam",       // ichida "mijoz"
        )
        for (name in names) {
            val row = listOf(name, "+998901234567")
            assertEquals("'$name' ism sifatida saqlanishi kerak", name, PhoneDetect.detectName(row, 1))
        }
    }

    @Test
    fun `qisqa ism ham yo'qolmaydi`() {
        val row = listOf("7", "Aziz", "+998901234567")
        assertEquals("Aziz", PhoneDetect.detectName(row, 2))
    }

    /**
     * Regressiya: ism ustuni topilmay eski usulga qaytilganda, "Holat" ustunidagi
     * uzun matn ism deb olinardi va HAMMA kontakt "To'lov kutilmoqda" bo'lib qolardi.
     */
    @Test
    fun `takrorlanuvchi holat matni ism sifatida olinmaydi`() {
        val row = listOf("sinov 1", "+998901234567", "To'lov kutilmoqda")

        // himoyasiz: eng uzun matn yutadi - aynan shu xato edi
        assertEquals("To'lov kutilmoqda", PhoneDetect.detectName(row, 1))

        // himoya bilan: haqiqiy yorliq tanlanadi
        assertEquals(
            "sinov 1",
            PhoneDetect.detectName(row, 1, excluded = setOf("To'lov kutilmoqda"))
        )
    }

    @Test
    fun `dublikat kaliti turli formatlarda bir xil`() {
        val key = PhoneDetect.dedupeKey("+998901234567")
        assertEquals(key, PhoneDetect.dedupeKey("998901234567"))
        assertEquals(key, PhoneDetect.dedupeKey("901234567"))
        assertEquals(key, PhoneDetect.dedupeKey("90 123 45 67"))
        assertEquals(key, PhoneDetect.dedupeKey("+998 (90) 123-45-67"))
    }
}
