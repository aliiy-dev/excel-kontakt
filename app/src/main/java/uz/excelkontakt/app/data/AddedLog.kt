package uz.excelkontakt.app.data

import android.content.Context
import java.io.File

/**
 * Ilova qo'shgan kontaktlarning ID'larini yozib boradi.
 *
 * Hozir ishlatilmaydi. Keyinchalik "hammasini bekor qilish" tugmasi kerak bo'lsa,
 * qaysi kontaktlarni ilova qo'shganini bilish SHART - aks holda telefondagi
 * eski kontaktlardan ajratib bo'lmaydi. Shuning uchun hoziroq yozib qo'yamiz.
 */
object AddedLog {

    private const val FILE_NAME = "qoshilgan_kontaktlar.txt"

    fun record(context: Context, rawContactIds: List<Long>) {
        if (rawContactIds.isEmpty()) return
        try {
            val stamp = System.currentTimeMillis()
            File(context.filesDir, FILE_NAME).appendText(
                rawContactIds.joinToString("\n", postfix = "\n") { "$stamp|$it" }
            )
        } catch (e: Exception) {
            // log yozilmasa ham asosiy ish buzilmasin
        }
    }

    fun recordedIds(context: Context): List<Long> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return emptyList()
        return file.readLines().mapNotNull { it.substringAfter('|', "").toLongOrNull() }
    }
}
