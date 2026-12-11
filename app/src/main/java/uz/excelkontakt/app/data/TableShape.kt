package uz.excelkontakt.app.data

/**
 * Jadvalning shaklini aniqlaydi: ism qaysi ustunda, telefon qaysi ustunda.
 *
 * NEGA KERAK: avval har bir QATORDAGI eng uzun matn ism deb olinardi. Lekin jadvalda
 * "Holat", "Izoh" yoki "Manzil" ustuni bo'lsa, u ism-familiyadan uzunroq bo'ladi va
 * ism o'rniga o'sha matn olinadi. Haqiqiy faylda sinaganda 103 kontaktdan 44 tasi
 * "✅ Kontaktga qo'shildi" deb nomlangan edi.
 *
 * YECHIM: qaror qator bo'yicha emas, USTUN bo'yicha bir marta qabul qilinadi.
 * Eng kuchli belgi - QAYTARILMASLIK: ismlar deyarli hammasi har xil, holat/izoh
 * ustunida esa bir necha qiymat yuz marta takrorlanadi.
 */
object TableShape {

    private val NAME_HEADER = Regex(
        "(ism|f\\.?i\\.?sh|f\\.?i\\.?o|familiya|фамилия|имя|ф\\.?и\\.?о|name|hodim|xodim)",
        RegexOption.IGNORE_CASE
    )

    /** Telefon eng ko'p qaysi ustunda uchraydi. Topilmasa -1. */
    fun phoneColumn(rows: List<List<String?>>, countryCode: String): Int {
        val hits = HashMap<Int, Int>()
        for (row in rows) {
            for ((i, cell) in row.withIndex()) {
                if (PhoneDetect.detectPhone(cell, countryCode) != null) {
                    hits[i] = (hits[i] ?: 0) + 1
                }
            }
        }
        return hits.maxByOrNull { it.value }?.key ?: -1
    }

    /**
     * Ism-familiya qaysi ustunda. Ishonchli ustun topilmasa -1
     * (u holda eski "qatordagi eng uzun matn" usuliga qaytiladi).
     */
    fun nameColumn(rows: List<List<String?>>, phoneColumn: Int): Int {
        if (rows.isEmpty()) return -1
        val width = rows.maxOf { it.size }
        if (width == 0) return -1

        val header = rows.firstOrNull().orEmpty()
        var bestColumn = -1
        var bestScore = 0.0

        for (col in 0 until width) {
            if (col == phoneColumn) continue

            val values = rows.mapNotNull { row ->
                row.getOrNull(col)?.trim()?.takeIf { it.isNotEmpty() }
            }
            // juda kam to'ldirilgan ustun ism ustuni bo'la olmaydi
            if (values.size < 2 || values.size < rows.size / 3) continue

            val nameShaped = values.count { looksLikePersonName(it) }
            val shapeRatio = nameShaped.toDouble() / values.size
            // Ismga o'xshamaydigan ustun (raqamlar, sanalar, summalar) - darhol chetga
            if (shapeRatio < 0.5) continue

            // ID / yorliq ustunini chetlab o'tamiz: "Kontrakt № 10519", "Shartnoma 445"
            // kabi ustunda faqat RAQAM o'zgaradi, matn qismi hamma qatorda bir xil.
            // Ismlarda esa aynan matn qismi har xil bo'ladi.
            if (looksLikeIdColumn(values)) continue

            val distinctRatio = values.distinct().size.toDouble() / values.size
            val headerBonus =
                if (header.getOrNull(col)?.let { NAME_HEADER.containsMatchIn(it) } == true) 1.0 else 0.0

            // Ism odatda 1-3 so'z ("Karimov Alisher Akmalovich"), manzil/izoh esa 4+
            // ("Andijon shahar Bobur ko'chasi 45-uy"). Bu ikkalasini ajratadi.
            val avgWords = values.map { wordCount(it) }.average()
            val lengthBonus = if (avgWords <= 3.2) 0.5 else 0.0

            val score = shapeRatio + distinctRatio + headerBonus + lengthBonus
            if (score > bestScore) {
                bestScore = score
                bestColumn = col
            }
        }

        // Faqat ishonchli natija qabul qilinadi. Haqiqiy ism ustuni kamida
        // 1.0 (shakl) + 1.0 (qaytarilmaslik) + 0.5 (so'z soni) = 2.5 to'playdi.
        // Takrorlanuvchi holat ustuni ~1.5 dan oshmaydi -> chetda qoladi va
        // eski "qatordagi eng uzun matn" usuliga qaytiladi.
        return if (bestScore >= 2.0) bestColumn else -1
    }

    /**
     * 1-4 so'zdan iborat, harflari ustun matn - ism ustuniga o'xshaydi.
     *
     * Raqam BUTUNLAY taqiqlanmaydi: `Karimov Alisher 2-smena` yoki `sinov 1 -a` kabi
     * yozuvlar ham ism ustunida uchraydi. Lekin harflar kamida yarmini tashkil qilishi
     * kerak - shunda `58 850 000` (summa), `2026-07-21` (sana), `45-uy` (manzil bo'lagi)
     * ism deb qabul qilinmaydi.
     */
    fun looksLikePersonName(value: String): Boolean {
        val s = value.trim()
        if (s.length !in 3..60) return false
        if (wordCount(s) !in 1..4) return false
        if (PhoneDetect.looksLikeLabel(s)) return false
        val dense = s.filter { !it.isWhitespace() }
        if (dense.isEmpty()) return false
        val letters = dense.count { it.isLetter() }
        return letters * 2 >= dense.length
    }

    private fun wordCount(value: String): Int =
        value.trim().split(Regex("\\s+")).count { it.isNotEmpty() }

    /**
     * Ustun ID/yorliq ustunimi? Har bir katakdan raqam va belgilarni olib tashlaymiz -
     * qolgan MATN qismi deyarli hamma qatorda bir xil bo'lsa, bu ID ustuni.
     *
     * `Kontrakt № 10519`, `Kontrakt № 316` -> matn qismi "kontrakt" (1 xil) -> ID ustuni.
     * `MIRVAKULOV BEZOD`, `ISMAILOVA ZERA` -> matn qismi har xil -> ism ustuni.
     */
    private fun looksLikeIdColumn(values: List<String>): Boolean {
        val letterForms = values
            .map { v -> v.filter { it.isLetter() }.lowercase() }
            .filter { it.isNotEmpty() }
        if (letterForms.size < 5) return false
        val distinct = letterForms.distinct().size
        // Kichik jadvalda: 1-2 xil matn qismi. Kattasida: 15% dan kam.
        return distinct <= 2 || distinct.toDouble() / letterForms.size < 0.15
    }

    /**
     * Jadvalda ko'p marta takrorlanadigan matnlar - bular holat/kategoriya qiymatlari
     * ("To'lov kutilmoqda", "Bajarildi"), odam ismi emas.
     *
     * Ism ustuni ishonchli topilmay, "qatordagi eng uzun matn" usuliga qaytilganda
     * shu ro'yxat himoya bo'lib turadi: aks holda holat matni ismdan uzun bo'lsa,
     * hamma kontakt o'sha nom bilan saqlanib qolardi.
     */
    fun repeatedValues(rows: List<List<String?>>, minCount: Int = 3): Set<String> {
        val counts = HashMap<String, Int>()
        for (row in rows) {
            for (cell in row) {
                val s = cell?.trim() ?: continue
                if (s.isEmpty()) continue
                counts[s] = (counts[s] ?: 0) + 1
            }
        }
        return counts.filterValues { it >= minCount }.keys
    }

    /** Sarlavha qatorini kontakt sifatida olmaslik uchun. */
    fun looksLikeHeaderRow(row: List<String?>, countryCode: String): Boolean {
        if (row.any { PhoneDetect.detectPhone(it, countryCode) != null }) return false
        val texts = row.mapNotNull { it?.trim() }.filter { it.isNotEmpty() }
        if (texts.isEmpty()) return false
        return texts.any { NAME_HEADER.containsMatchIn(it) } ||
            texts.any { Regex("(telefon|телефон|raqam|номер|phone)", RegexOption.IGNORE_CASE).containsMatchIn(it) }
    }
}
