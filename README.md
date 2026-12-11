# Excel → Kontakt

**Excel → Kontakt** — telefon ichidagi `.xlsx` (va `.csv`) fayllardan ism-familiya hamda telefon raqamlarini o'qib, **telefon kontaktlariga** qo'shadigan ochiq kodli Android ilova (Kotlin + Jetpack Compose).

Telefon kontaktlarga Excel fayldan raqam o'tkazish (`excel kontakt import`, `telefon kontaktlarga excel`) uchun yengil, internetsiz ishlaydigan vosita.

---

## ✨ Imkoniyatlar

- **To'liq oflayn** — internet kerak emas, barcha ma'lumotlar faqat telefon ichida qayta ishlanadi.
- **Istalgan ustun tartibi** — jadval ustunlari qanday joylashgan bo'lishidan qat'i nazar ishlaydi.
- **Avtomatik aniqlash** — telefon raqami va ism-familiya ustunlarini o'zi topadi.
- **Dublikatlarni o'tkazib yuboradi** — telefonda allaqachon mavjud bo'lgan raqamlar qayta qo'shilmaydi.
- **Summa va ID ustunlari bilan adashtirmaydi** — qarz/summa (`58 850 000`, `1500000`) telefon deb, `Kontrakt № 10519` yoki takrorlanuvchi holat matnlari ism deb olinmaydi.
- **Qo'shimcha qulayliklar** — ism oldiga prefiks qo'shish (masalan, `AS`), kontaktlarni telefonning o'ziga yoki Google akkauntiga saqlash, Telegram yoki fayl menejeridan faylni to'g'ridan-to'g'ri ochish/ulashish.

### Qo'llab-quvvatlanadigan telefon formatlari

| Excel'da yozilgan | Kontaktga tushadi |
|---|---|
| `+998901234567` | `+998901234567` |
| `998 90 123 45 67` | `+998901234567` |
| `901234567` | `+998901234567` |
| `90-123-45-67` | `+998901234567` |

> **Eslatma:** `.xlsx` va `.csv` fayllar qo'llab-quvvatlanadi. Eski `.xls` formati ishlamaydi — avval Excel'da `Save As → Excel Workbook (*.xlsx)` qilib saqlang.

---

## 📱 Qanday ishlatiladi

1. **Kontaktlarga ruxsat bering** — ilova ochilganda `READ_CONTACTS` va `WRITE_CONTACTS` ruxsatlarini tasdiqlang.
2. **`.xlsx` faylni tanlang** — ilova ichidan *Faylni tanlash* tugmasini bosing yoki Telegram/fayl menejeridan faylni **Excel → Kontakt** orqali oching.
3. **Ro'yxatni tekshiring** — topilgan kontaktlarni ko'zdan kechiring, keraksizlaridan belgini oling, xohlasangiz ism oldiga qo'shimcha (prefiks) yozing va saqlash joyini (telefon yoki Google akkaunt) tanlang.
4. **Qo'shish** — tugmani bosing va yakuniy hisobotni ko'ring.

---

## 📄 Namuna fayl

Repozitoriyda sinov uchun [`sinov-namuna.xlsx`](sinov-namuna.xlsx) fayli mavjud. Unda haqiqiy shaxsiy ma'lumotlar yo'q — faqat soxta sinov qatorlari (`sinov 1 -a` kabi yorliqlar) bo'lib, turli raqam formatlari, dublikat, bo'sh katak, mobil bo'lmagan raqam va qarz summasi ustunini tekshirish uchun mo'ljallangan.

---

## 🛠️ Build qilish

> **Muhim:** Repozitoriyda tayyor APK fayli **yo'q** — ilovani o'zingiz build qilib olasiz.

Talablar: **JDK 17**, **Android SDK 35** (`minSdk = 24`, Android 7.0+).

- **Android Studio orqali:** loyihani Android Studio'da oching va `Build → Build APK(s)` ni tanlang.
- **Terminal orqali:**

```bash
# Windows
gradlew.bat assembleDebug

# Linux / macOS
./gradlew assembleDebug
```

Tayyor APK fayli `app/build/outputs/apk/debug/` papkasida (`app-debug.apk`) paydo bo'ladi.

---

## 🗂️ Kod tuzilishi

Asosiy kod `app/src/main/java/uz/excelkontakt/app/` papkasida joylashgan:

- `data/XlsxReader.kt` — `.xlsx` (ZIP+XML, Apache POI'siz) va `.csv` fayllarni o'qiydi.
- `data/PhoneDetect.kt` — katakdan telefon raqami va ism-familiyani aniqlaydi, normalizatsiya qiladi.
- `data/TableShape.kt` — jadvaldagi telefon va ism ustunlarini aniqlaydi, ID va takrorlanuvchi holat ustunlarini ajratadi.
- `data/ContactWriter.kt` — mavjud raqamlarni tekshirib, yangi kontaktlarni telefon yoki tanlangan akkauntga yozadi.
- `data/AddedLog.kt` — qo'shilgan kontakt ID'larini ichki faylga yozib boradi.
- `ui/MainViewModel.kt` — ekran holati, fayl yuklash va kontakt qo'shish jarayonini boshqaradi.
- `ui/AppScreens.kt` — Jetpack Compose ekranlari (ruxsat, fayl tanlash, ko'rib chiqish, jarayon va natija).
- `MainActivity.kt` — ilovaning kirish nuqtasi, ruxsatlar va tashqi fayl intentlarini (`VIEW`/`SEND`) qayta ishlaydi.

---

## 🧪 Testlar

Unit testlar `app/src/test/` papkasida joylashgan (telefon yoki emulyator talab qilmaydi):

```bash
# Windows
gradlew.bat test

# Linux / macOS
./gradlew test
```

---

## 📜 Litsenziya

[MIT License](LICENSE)

---

## 🌍 English Summary

**Excel → Kontakt** is an open-source, offline **excel to contacts android** / **xlsx contacts import app** built with Kotlin and Jetpack Compose.

- **Offline & private:** parses `.xlsx` (via `ZipInputStream` + `SAXParser`, no Apache POI) and `.csv` files directly on the device with zero internet access.
- **Smart column detection:** works with any column order, auto-detects phone and name columns, ignores debt/amount numbers and ID/status columns, and skips phone numbers already saved on the phone.
- **Sample file:** try [`sinov-namuna.xlsx`](sinov-namuna.xlsx) (fake test data).
- **Build from source:** no prebuilt APK is included in this repository. Open in Android Studio or run `gradlew.bat assembleDebug` (Windows) / `./gradlew assembleDebug` (Linux/macOS); the APK is generated in `app/build/outputs/apk/debug/`. Run unit tests with `./gradlew test`.
- **License:** MIT.
