package uz.excelkontakt.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.excelkontakt.app.BuildConfig
import uz.excelkontakt.app.data.AddResult
import uz.excelkontakt.app.data.Contact
import uz.excelkontakt.app.data.ParseResult

// ---------------------------------------------------------------- ruxsat ekrani

@Composable
fun PermissionScreen(deniedOnce: Boolean, onRequest: () -> Unit, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Default.Contacts, null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(20.dp))
        Text(
            "Kontaktlarga ruxsat kerak",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Ilova ikki narsa uchun ruxsat so'raydi:\n\n" +
                "• YOZISH — Excel'dagi raqamlarni kontaktga qo'shish uchun\n" +
                "• O'QISH — telefonda allaqachon bor raqamni qayta qo'shmaslik uchun\n\n" +
                "Ma'lumotlaringiz hech qayerga yuborilmaydi — hamma ish telefon ichida bo'ladi.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onRequest,
            modifier = Modifier.fillMaxWidth().height(54.dp),
        ) { Text("Ruxsat berish", fontSize = 16.sp) }

        if (deniedOnce) {
            Spacer(Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Ruxsat berilmadi",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE65100),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Agar oyna qayta chiqmasa, ruxsatni qo'lda yoqish kerak.\n" +
                            "Xiaomi / Redmi telefonlarda ko'pincha shunday bo'ladi.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onOpenSettings) { Text("Sozlamalarni ochish") }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 1. fayl tanlash

@Composable
fun PickScreen(busy: Boolean, onPick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (busy) {
            CircularProgressIndicator()
            Spacer(Modifier.height(20.dp))
            Text("Fayl o'qilyapti…", style = MaterialTheme.typography.bodyLarge)
            return@Column
        }

        Icon(
            Icons.Default.UploadFile, null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(24.dp))
        Text(
            "Excel faylni tanlang",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Ism-familiya va telefon raqami yozilgan faylni tanlang.\n" +
                "Ustunlar qanday tartibda bo'lsa ham ilova o'zi topadi.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onPick,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text("Faylni tanlash", fontSize = 17.sp) }
        Spacer(Modifier.height(14.dp))
        Text(
            "Qo'llab-quvvatlanadi: .xlsx va .csv",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Versiya ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ---------------------------------------------------------------- 2. ro'yxat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    state: UiState,
    onToggle: (String) -> Unit,
    onSelectAll: () -> Unit,
    onSelectNone: () -> Unit,
    onPrefixChange: (String) -> Unit,
    onAccountChange: (Int) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
) {
    val parse: ParseResult = state.parse ?: return
    var menuOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        state.fileName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 17.sp,
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Bekor") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                ),
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp) {
                Column(Modifier.padding(16.dp)) {
                    Button(
                        onClick = onAdd,
                        enabled = state.selected.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                    ) {
                        Text("${state.selected.size} ta kontaktni qo'shish", fontSize = 16.sp)
                    }
                }
            }
        },
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(bottom = 12.dp),
        ) {
            item {
                Column(Modifier.padding(16.dp)) {
                    SummaryCard(parse)
                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = state.prefix,
                        onValueChange = onPrefixChange,
                        label = { Text("Ism oldiga qo'shimcha (ixtiyoriy)") },
                        placeholder = { Text("masalan: AS") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        supportingText = {
                            Text(
                                if (state.prefix.isBlank()) {
                                    "Bo'sh qoldirsangiz ism o'zgarmaydi"
                                } else {
                                    "Kontakt shunday saqlanadi: " +
                                        "${state.prefix.trim()} " +
                                        (parse.contacts.firstOrNull()?.name?.ifBlank { null } ?: "Alisher")
                                }
                            )
                        },
                    )
                    Spacer(Modifier.height(12.dp))

                    ExposedDropdownMenuBox(
                        expanded = menuOpen,
                        onExpandedChange = { menuOpen = it },
                    ) {
                        OutlinedTextField(
                            value = state.account?.label ?: "Telefonda saqlansin",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Qayerga saqlansin") },
                            trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                        ) {
                            state.accounts.forEachIndexed { index, account ->
                                DropdownMenuItem(
                                    text = { Text(account.label) },
                                    onClick = { onAccountChange(index); menuOpen = false },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Tanlangan: ${state.selected.size} / ${parse.contacts.size}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onSelectAll) { Text("Hammasi") }
                        TextButton(onClick = onSelectNone) { Text("Hech biri") }
                    }
                }
                HorizontalDivider()
            }

            items(parse.contacts, key = { it.phone }) { contact ->
                ContactRow(
                    contact = contact,
                    checked = contact.phone in state.selected,
                    onToggle = { onToggle(contact.phone) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            }

            if (parse.noPhoneNames.isNotEmpty()) {
                item {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "⚠️ Raqami topilmagan qatorlar (${parse.noPhoneNames.size})",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE65100),
                        )
                        Spacer(Modifier.height(8.dp))
                        parse.noPhoneNames.take(50).forEach {
                            Text("• $it", style = MaterialTheme.typography.bodySmall)
                        }
                        if (parse.noPhoneNames.size > 50) {
                            Text(
                                "… va yana ${parse.noPhoneNames.size - 50} ta",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(parse: ParseResult) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "${parse.contacts.size} ta telefon raqami topildi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(4.dp))
            val extras = buildList {
                add("${parse.rowCount} qator o'qildi")
                if (parse.sheetCount > 1) add("${parse.sheetCount} ta varaq")
                if (parse.noPhoneNames.isNotEmpty()) {
                    add("${parse.noPhoneNames.size} qatorda raqam yo'q")
                }
            }
            Text(
                extras.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun ContactRow(contact: Contact, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Text(
                contact.name.ifBlank { "(ismsiz)" },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (contact.name.isBlank()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                contact.phone,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------- 3. jarayon

@Composable
fun WorkingScreen(done: Int, total: Int) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Kontaktga qo'shilyapti…",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(24.dp))
        LinearProgressIndicator(
            progress = { if (total > 0) done.toFloat() / total else 0f },
            modifier = Modifier.fillMaxWidth().height(10.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text("$done / $total", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(24.dp))
        Text(
            "Ilovani yopmang.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ---------------------------------------------------------------- 4. natija

@Composable
fun DoneScreen(result: AddResult, noPhoneCount: Int, onStartOver: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(32.dp))
        Icon(
            Icons.Default.CheckCircle, null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text("Tayyor", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(28.dp))

        ResultRow("✅", "Kontaktga qo'shildi", result.added, Color(0xFFE8F5E9))
        if (result.skipped > 0) {
            Spacer(Modifier.height(10.dp))
            ResultRow("⏭️", "Allaqachon telefonda bor edi", result.skipped, Color(0xFFF1F1F1))
        }
        if (noPhoneCount > 0) {
            Spacer(Modifier.height(10.dp))
            ResultRow("⚠️", "Excel'da raqami yo'q edi", noPhoneCount, Color(0xFFFFF3E0))
        }
        if (result.failed > 0) {
            Spacer(Modifier.height(10.dp))
            ResultRow("❌", "Qo'shib bo'lmadi", result.failed, Color(0xFFFFEBEE))
        }

        Spacer(Modifier.height(36.dp))
        Button(
            onClick = onStartOver,
            modifier = Modifier.fillMaxWidth().height(54.dp),
        ) { Text("Yana fayl yuklash", fontSize = 16.sp) }
        Spacer(Modifier.height(16.dp))
        Text(
            "Kontaktlar ilovasini ochib tekshirib ko'ring.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ResultRow(emoji: String, label: String, count: Int, bg: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg, RoundedCornerShape(12.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 22.sp)
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            "$count",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

// ---------------------------------------------------------------- xato oynasi

@Composable
fun ErrorDialog(message: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
            ) { Text("Tushunarli") }
        },
        title = { Text("Xatolik") },
        text = { Box(Modifier.verticalScroll(rememberScrollState())) { Text(message) } },
    )
}
