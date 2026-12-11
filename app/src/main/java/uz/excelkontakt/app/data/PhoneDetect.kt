package uz.excelkontakt.app.data

import java.math.BigDecimal

/**
 * Excel katagidan telefon raqami va ism-familiyani aniqlaydi.
 *
 * Mantiq `employee-telegram-adder/add_employees.py` dan ko'chirilgan
 * (`detect_phone` / `detect_name`) - u haqiqiy ro'yxatlarda sinovdan o'tgan.
 *
 * Bu fayl Android API'siga tegmaydi -> oddiy JVM testida ham ishlaydi.
 */
object PhoneDetect {

    const val DEFAULT_COUNTRY_CODE = "998"

    private val NON_DIGIT = Regex("\\D")
    private val SCIENTIFIC = Regex("^-?\\d+(\\.\\d+)?[eE][+-]?\\d+$")
    private val TRAILING_ZEROS = Regex("^(\\d+)\\.0+$")

    /**
     * Excel raqamli katakni matnga aylantirganda `9.98901234567E11` yoki
     * `998901234567.0` ko'rinishida kelishi mumkin - ularni tozalaymiz.
     * Aks holda keraksiz raqamlar qo'shilib, telefon "noto'g'ri uzunlik" deb tashlanardi.
     */
    private fun normalizeNumeric(raw: String): String {
        val s = raw.trim()
        if (SCIENTIFIC.matches(s)) {
            return try {
                BigDecimal(s).toBigInteger().toString()
            } catch (e: NumberFormatException) {
                s
            }
        }
        TRAILING_ZEROS.matchEntire(s)?.let { return it.groupValues[1] }
        return s
    }

    /**
     * Katak qiymati telefonga o'xshasa `+998XXXXXXXXX` qaytaradi, aks holda `null`.
     *
     * Qarz summalari (masalan `58 850 000`) telefon EMAS - chunki:
     *  - `998` bilan boshlanuvchi 12 xonali, yoki
     *  - `9` bilan boshlanuvchi 9 xonali
     * shartlariga tushmaydi.
     */
    fun detectPhone(raw: String?, countryCode: String = DEFAULT_COUNTRY_CODE): String? {
        if (raw.isNullOrBlank()) return null
        var digits = NON_DIGIT.replace(normalizeNumeric(raw), "")
        if (digits.isEmpty()) return null
        if (digits.startsWith("00")) digits = digits.substring(2)

        // 998 bilan boshlanuvchi to'liq raqam
        if (digits.startsWith(countryCode) && digits.length == countryCode.length + 9) {
            return "+$digits"
        }
        // kodsiz 9 xonali mobil (faqat 9 bilan boshlansa)
        if (digits.length == 9 && digits[0] == '9') {
            return "+$countryCode$digits"
        }
        return null
    }

    /**
     * Jadval SARLAVHALARI - bular ism emas.
     *
     * DIQQAT: bu ro'yxat katak ichidan qism-satr sifatida qidiriladi, shuning uchun
     * unga qisqa/umumiy so'z qo'shib bo'lmaydi. Masalan `jami` qo'shilsa "Jami`la",
     * `sana` qo'shilsa "Sana`yev", `raqam` qo'shilsa "Raqam`ov" ismlari yo'qoladi.
     * Faqat ism bo'la olmaydigan so'zlar turishi kerak.
     */
    private val NAME_BAD = Regex(
        "(kontrakt|контракт|раис|устоз|oila|оила|f\\.?i\\.?sh|summa|сумма|qarz|" +
            "rasrochka|rassrochka|рассрочка|klentlar|oylik|umumiy|" +
            "telefon|телефон|numer|номер|shartnoma|адрес|" +
            "trade xuaksin|arif solar|mchj|bugungacha)",
        RegexOption.IGNORE_CASE
    )
    private val HAS_LETTER = Regex("[A-Za-zА-Яа-яЎўҚқҒғҲҳ’ʼ‘]")

    /**
     * Katak jadval yorlig'imi ("Kontrakt № 10519", "Qarz summasi", "Shartnoma 445")?
     * Bunday qiymat odam ismi bo'la olmaydi - na ism sifatida olinadi,
     * na uning ustuni "ism ustuni" deb tanlanadi.
     */
    fun looksLikeLabel(value: String): Boolean = NAME_BAD.containsMatchIn(value)

    /**
     * Qatordagi ism-familiyani topadi: eng uzun "matnli" katak.
     * Sarlavha so'zlari (`summa`, `qarz`, `F.I.SH` ...) hisobga olinmaydi.
     *
     * @param phoneCellIndex telefon topilgan katak indeksi - u ism bo'la olmaydi
     */
    fun detectName(
        row: List<String?>,
        phoneCellIndex: Int,
        /** Jadvalda ko'p takrorlanadigan qiymatlar - holat/kategoriya, ism emas */
        excluded: Set<String> = emptySet(),
    ): String {
        // 1-urinish: uzunroq matnlar (haqiqiy ism-familiya odatda 6+ belgi)
        pickLongest(row, phoneCellIndex, minLen = 6, excluded)?.let { return it }
        // 2-urinish: qisqa ismlar ham yo'qolmasin ("Aziz", "Olim")
        pickLongest(row, phoneCellIndex, minLen = 3, excluded)?.let { return it }
        return ""
    }

    private fun pickLongest(
        row: List<String?>,
        skipIndex: Int,
        minLen: Int,
        excluded: Set<String>,
    ): String? {
        var best: String? = null
        for ((i, v) in row.withIndex()) {
            if (i == skipIndex || v == null) continue
            val s = v.trim()
            if (s.length < minLen) continue
            if (s in excluded) continue
            if (!HAS_LETTER.containsMatchIn(s)) continue
            if (NAME_BAD.containsMatchIn(s)) continue
            if (best == null || s.length > best!!.length) best = s
        }
        return best
    }

    /**
     * Dublikat tekshiruvi uchun kalit: raqamning oxirgi 9 xonasi.
     * `+998901234567`, `998901234567`, `901234567`, `90 123 45 67` -> bir xil kalit.
     */
    fun dedupeKey(phone: String): String {
        val digits = NON_DIGIT.replace(phone, "")
        return if (digits.length > 9) digits.takeLast(9) else digits
    }
}
