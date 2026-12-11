package uz.excelkontakt.app.data

import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.Context
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.RawContacts

/** Kontakt qayerga yozilsin. `type == null` -> telefonning o'zida (akkauntsiz). */
data class TargetAccount(
    val name: String?,
    val type: String?,
    val label: String,
)

data class AddResult(
    val added: Int,
    val skipped: Int,
    val failed: Int,
)

class ContactWriter(private val context: Context) {

    /**
     * Telefondagi hamma mavjud raqamni BIR MARTA o'qib, oxirgi 9 xonasi bo'yicha
     * to'plamga soladi. Shundan keyin har bir Excel qatorini tekshirish - O(1).
     * (Har raqam uchun alohida so'rov yuborilsa 500 ta raqamda ilova qotib qolardi.)
     */
    fun existingPhoneKeys(): Set<String> {
        val keys = HashSet<String>()
        context.contentResolver.query(
            Phone.CONTENT_URI, arrayOf(Phone.NUMBER), null, null, null
        )?.use { c ->
            val idx = c.getColumnIndexOrThrow(Phone.NUMBER)
            while (c.moveToNext()) {
                val number = c.getString(idx) ?: continue
                val key = PhoneDetect.dedupeKey(number)
                if (key.length >= 7) keys.add(key)
            }
        }
        return keys
    }

    /**
     * Telefonda mavjud kontakt akkauntlari.
     * `AccountManager` ishlatilmaydi - u qo'shimcha GET_ACCOUNTS ruxsatini talab qiladi.
     * RawContacts jadvalidan o'qish READ_CONTACTS bilan yetarli.
     */
    fun availableAccounts(): List<TargetAccount> {
        val out = LinkedHashSet<TargetAccount>()
        out.add(TargetAccount(null, null, "Telefonda saqlansin"))
        try {
            context.contentResolver.query(
                RawContacts.CONTENT_URI,
                arrayOf(RawContacts.ACCOUNT_NAME, RawContacts.ACCOUNT_TYPE),
                null, null, null
            )?.use { c ->
                val ni = c.getColumnIndexOrThrow(RawContacts.ACCOUNT_NAME)
                val ti = c.getColumnIndexOrThrow(RawContacts.ACCOUNT_TYPE)
                while (c.moveToNext()) {
                    val name = c.getString(ni) ?: continue
                    val type = c.getString(ti) ?: continue
                    out.add(TargetAccount(name, type, labelFor(name, type)))
                }
            }
        } catch (e: Exception) {
            // ruxsat yo'q yoki qurilma cheklagan - hech bo'lmasa "Telefonda" varianti qoladi
        }
        return out.toList()
    }

    private fun labelFor(name: String, type: String): String = when {
        type.contains("google", ignoreCase = true) -> "Google: $name"
        type.contains("sim", ignoreCase = true) -> "SIM: $name"
        else -> name
    }

    /**
     * Kontaktlarni qo'shadi. Telefonda allaqachon bor raqamlar o'tkazib yuboriladi.
     *
     * @param onProgress (bajarildi, jami) - har bir to'plamdan keyin chaqiriladi
     */
    fun add(
        contacts: List<Contact>,
        prefix: String,
        account: TargetAccount,
        existingKeys: Set<String>,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): AddResult {
        val toAdd = ArrayList<Contact>()
        var skipped = 0
        for (c in contacts) {
            if (PhoneDetect.dedupeKey(c.phone) in existingKeys) skipped++ else toAdd.add(c)
        }

        var added = 0
        var failed = 0
        val newIds = ArrayList<Long>()
        val total = toAdd.size

        // 100 ta kontakt = 300 ta amal. ContentProvider bitta to'plamda ~500 tani ko'taradi.
        for (chunk in toAdd.chunked(100)) {
            val ids = applyChunk(chunk, prefix, account)
            if (ids != null) {
                added += chunk.size
                newIds += ids
            } else {
                // To'plam yiqildi - bitta xato qator qolganini yo'q qilmasin,
                // shuning uchun bittalab qayta urinamiz.
                for (single in chunk) {
                    val one = applyChunk(listOf(single), prefix, account)
                    if (one != null) { added++; newIds += one } else failed++
                }
            }
            onProgress(added + failed, total)
        }

        if (newIds.isNotEmpty()) AddedLog.record(context, newIds)
        return AddResult(added = added, skipped = skipped, failed = failed)
    }

    /** Muvaffaqiyatli bo'lsa yangi rawContactId ro'yxati, aks holda null. */
    private fun applyChunk(
        chunk: List<Contact>,
        prefix: String,
        account: TargetAccount,
    ): List<Long>? {
        val ops = ArrayList<ContentProviderOperation>(chunk.size * 3)
        for (contact in chunk) {
            val backRef = ops.size
            ops.add(
                ContentProviderOperation.newInsert(RawContacts.CONTENT_URI)
                    .withValue(RawContacts.ACCOUNT_TYPE, account.type)
                    .withValue(RawContacts.ACCOUNT_NAME, account.name)
                    .build()
            )
            ops.add(
                ContentProviderOperation.newInsert(Data.CONTENT_URI)
                    .withValueBackReference(Data.RAW_CONTACT_ID, backRef)
                    .withValue(Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(StructuredName.DISPLAY_NAME, displayName(contact, prefix))
                    .build()
            )
            ops.add(
                ContentProviderOperation.newInsert(Data.CONTENT_URI)
                    .withValueBackReference(Data.RAW_CONTACT_ID, backRef)
                    .withValue(Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE)
                    .withValue(Phone.NUMBER, contact.phone)
                    .withValue(Phone.TYPE, Phone.TYPE_MOBILE)
                    .build()
            )
        }
        return try {
            val results = context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            results.mapNotNull { r ->
                r.uri?.takeIf { it.toString().contains("raw_contacts") }
                    ?.let { runCatching { ContentUris.parseId(it) }.getOrNull() }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun displayName(contact: Contact, prefix: String): String {
        val base = contact.name.ifBlank { contact.phone }
        val p = prefix.trim()
        return if (p.isEmpty()) base else "$p $base"
    }
}
