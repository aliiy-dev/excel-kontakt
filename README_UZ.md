# Excel → Kontakt (Android ilova)

Excel faylni tanlaysiz — ichidagi ism-familiya va telefon raqamlari **telefon
kontaktiga** avtomatik qo'shiladi.

- Internet **kerak emas** — hamma ish telefon ichida bo'ladi
- Ustunlar qanday tartibda bo'lsa ham ishlaydi (raqamni o'zi topadi)
- Telefonda **allaqachon bor** raqamlar qayta qo'shilmaydi
- Qarz summasi kabi ustunlarni telefon deb adashtirmaydi

---

> **Qaysi versiya turganini tekshiring.** Ilovaning birinchi ekranida pastda
> `Versiya 1.2` yozuvi bor. Agar u ko'rinmasa yoki boshqa raqam bo'lsa — eski APK,
> qaytadan o'rnating.

### O'zgarishlar

| Versiya | Nima |
|---|---|
| 1.2 | `Kontrakt № 10519` kabi ID ustuni ism deb olinmaydigan bo'ldi |
| 1.1 | Versiya ko'rsatildi; takrorlanuvchi holat matni ism bo'la olmaydi |
| 1.0 | Birinchi versiya |

## Telefonga o'rnatish

1. APK faylni o'zingiz yig'ing (pastdagi "APK yig'ish" bo'limiga qarang) va telefonga o'tkazing
   (USB kabel yoki Telegram "Saqlangan xabarlar").

   > **Muhim:** APK nomida versiya bor (`v1.2`). Telegram va telefon fayllarni **nomi
   > bo'yicha** eslab qoladi — nomi bir xil bo'lsa, yangi fayl yuborilganda ham eskisi
   > ochiladi. Shuning uchun har bir yangi versiya boshqa nom bilan chiqadi.
   >
   > Xuddi shu narsa **Excel fayllaringizga** ham tegishli: har oy `IYUN.xlsx` deb
   > yuborsangiz, telefon eski oyning faylini ochib yuborishi mumkin. Nomini
   > o'zgartirib turing (`IYUL.xlsx`, `IYUN-2.xlsx`) yoki Telegram keshini tozalang.
2. Telefonda faylni bosing → *"Noma'lum manbadan o'rnatish"* so'ralsa — ruxsat bering.
3. Ilova ochilganda **kontaktlarga ruxsat** so'raydi → **Ruxsat berish** ni bosing.

> Ruxsat oynasi chiqmasa (ko'pincha Xiaomi/Redmi'da): ilova ichidagi
> **"Sozlamalarni ochish"** tugmasini bosing → *Ruxsatlar* → *Kontaktlar* → **Ruxsat berish**.
> Ruxsat berib qaytganingizda ilova buni o'zi sezadi.

---

## Ikki xil ochish yo'li

**1-yo'l — Telegram'dan to'g'ridan-to'g'ri (tez):**
Telegram'da Excel faylni bosing → *"Ochish"* / *"Ulashish"* → **Excel → Kontakt** ni tanlang.
Ilova ochilib, ro'yxatni darrov ko'rsatadi.

**2-yo'l — ilovadan:**
Ilovani oching → **Faylni tanlash** → faylni toping.

---

## Ishlatish

> **Avval sinab ko'ring:** loyihada `sinov-namuna.xlsx` fayli bor — 10 qator, ichida
> **ism-familiya yo'q**, faqat `sinov 1 -a` kabi yorliqlar. Uni telefonga o'tkazib,
> birinchi bo'lib shu bilan sinang. Haqiqiy ro'yxatingizni keyin yuklaysiz.
>
> Namuna ataylab "qiyin" qilingan — har qatori bitta narsani tekshiradi:
>
> | Qator | Nimani tekshiradi | Kutilgan |
> |---|---|---|
> | 1–6 | turli raqam formatlari (`+998…`, `998 90 …`, `90-123-45-67`, kodsiz) | ✅ qo'shiladi |
> | 7 | 1-qator bilan bir xil raqam | ⏭️ dublikat, tashlanadi |
> | 8 | raqam katagi bo'sh | ⚠️ raqamsiz |
> | 9 | oddiy raqam | ✅ qo'shiladi |
> | 10 | `88 999 00 11` — mobil emas | ⚠️ raqamsiz |
>
> To'g'ri natija: **7 qo'shildi · 2 raqamsiz**. Qarz summasi ustuni (`58 850 000`)
> telefon deb olinmasligi, ism o'rniga `To'lov kutilmoqda` chiqmasligi kerak.

1. **Faylni tanlash** — `.xlsx` yoki `.csv` faylni tanlaysiz.
2. **Ro'yxatni ko'rish** — nechta raqam topilgani chiqadi. Kerak bo'lmaganini belgisini olib tashlaysiz.
   - **Ism oldiga qo'shimcha** — masalan `AS` yozsangiz kontakt `AS Alisher Karimov` bo'lib
     saqlanadi. Kontaktlardan qidirganda hammasi birga chiqadi. Bo'sh qoldirsangiz ism o'zgarmaydi.
   - **Qayerga saqlansin** — `Telefonda saqlansin` yoki Google akkauntingiz
     (Google tanlansangiz kontaktlar Google Contacts'ga ham sinxron bo'ladi).
3. **Qo'shish** — tugmani bosasiz, hisobot chiqadi.

---

## Excel fayl qanday bo'lishi kerak

Maxsus talab **yo'q**. Ilova har bir qatorni skanerlab telefon raqamiga o'xshash
katakni o'zi topadi, ism sifatida qatordagi eng uzun matnni oladi.

Tanilaydigan raqam ko'rinishlari:

| Excel'da yozilgan | Kontaktga tushadi |
|---|---|
| `+998901234567` | +998901234567 |
| `998 90 123 45 67` | +998901234567 |
| `901234567` | +998901234567 |
| `90-123-45-67` | +998901234567 |

Telefon **deb hisoblanmaydi**: `58 850 000`, `1500000` (qarz/summa ustunlari).

> **Eski `.xls` fayl ishlamaydi.** Excel'da oching → *Save As* →
> *Excel Workbook (\*.xlsx)* qilib saqlang.

---

## Kod qayerda nima qiladi

| Fayl | Vazifasi |
|---|---|
| `data/PhoneDetect.kt` | Katak telefonmi yoki ismmi — shuni aniqlaydi |
| `data/XlsxReader.kt` | `.xlsx` (ZIP+XML) va `.csv` ni o'qiydi, kutubxonasiz |
| `data/ContactWriter.kt` | Dublikatni tekshiradi va kontaktga to'plam bilan yozadi |
| `data/AddedLog.kt` | Qo'shilgan kontakt ID'larini yozib boradi (kelajakda "bekor qilish" uchun) |
| `ui/MainViewModel.kt` | Ilova holati |
| `ui/AppScreens.kt` | Ekranlar |

Telefon/ism aniqlash mantiqi `employee-telegram-adder/add_employees.py` dan ko'chirilgan —
u haqiqiy ro'yxatlarda sinovdan o'tgan.

---

## Dasturchi uchun

Kerakli asboblar (yo'llar misol, o'zingiznikiga moslang):

| Nima | Qayerda |
|---|---|
| JDK 17 | `C:\tools\jdk17` |
| Gradle 8.10.2 | `C:\tools\gradle-8.10.2` |
| Android SDK 35 | `%LOCALAPPDATA%\Android\Sdk` |

```powershell
$env:JAVA_HOME='C:\tools\jdk17'
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"

# testlar (telefon kerak emas)
.\gradlew.bat test

# APK yig'ish va versiyali nom bilan apk\ papkasiga chiqarish
.\gradlew.bat deliverApk
```

### Nima sinovdan o'tgan

Android 15 emulyatorida to'liq tekshirilgan (2026-07-21):

| Sinov | Natija |
|---|---|
| Ruxsat so'rash oqimi | ✅ ikkala ruxsat berildi |
| Telegram'dan ochish (VIEW intent) | ✅ fayl to'g'ridan-to'g'ri ochildi |
| 10 qatorli "qiyin" namuna | ✅ 7 raqam, 2 raqamsiz, dublikat tashlandi |
| Yorliqli ism (`sinov 1 -a` — ichida raqam) | ✅ ism ustuni to'g'ri tanildi |
| Qarz summasi (`58 850 000`) | ✅ telefon deb olinmadi |
| Prefiks (`AS`) | ✅ `AS Aliyev Bekzod` bo'lib saqlandi |
| **Aynan shu faylni qayta yuklash** | ✅ `0 qo'shildi / 7 allaqachon bor` — dublikat yaratilmadi |
| **500 qatorli fayl** | ✅ 500 kontakt qo'shildi, ~10 soniya |
| Qulash / ANR / xato | ✅ hech biri yo'q |
| **Haqiqiy mijozlar ro'yxati (117 qator)** | ✅ 103 kontakt, 103 tasi har xil ism |

33 ta avtomatik test ham o'tadi (`gradlew test`).

> Sinov faqat Android 15 da o'tkazilgan. Ilova Android 7 (API 24) dan boshlab ishlashi
> uchun yozilgan, lekin eski versiyada alohida sinalmagan.

### Haqiqiy fayl bilan tekshirish

`test-fayllar/` papkasiga haqiqiy `.xlsx` faylni qo'ying va `.\gradlew.bat test` ni
ishga tushiring. Konsolda shunday chiqadi:

```
[smoke] mijozlar.xlsx: 412 qator, 1 varaq -> 389 raqam (381 tasida ism bor), 14 qatorda raqam yo'q
```

Bu papka `.gitignore` da — shaxsiy ma'lumot git'ga tushmaydi, test faqat sanoq chiqaradi.
