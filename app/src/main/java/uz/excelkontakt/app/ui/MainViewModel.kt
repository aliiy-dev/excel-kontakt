package uz.excelkontakt.app.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uz.excelkontakt.app.data.AddResult
import uz.excelkontakt.app.data.Contact
import uz.excelkontakt.app.data.ContactWriter
import uz.excelkontakt.app.data.ExcelFormatException
import uz.excelkontakt.app.data.ParseResult
import uz.excelkontakt.app.data.TargetAccount
import uz.excelkontakt.app.data.XlsxReader

enum class Step { PICK, REVIEW, WORKING, DONE }

data class UiState(
    val step: Step = Step.PICK,
    val busy: Boolean = false,
    val error: String? = null,
    val fileName: String = "",
    val parse: ParseResult? = null,
    /** Tanlangan kontaktlarning telefon raqamlari */
    val selected: Set<String> = emptySet(),
    val prefix: String = "",
    val accounts: List<TargetAccount> = emptyList(),
    val accountIndex: Int = 0,
    val progressDone: Int = 0,
    val progressTotal: Int = 0,
    val result: AddResult? = null,
) {
    val contacts: List<Contact> get() = parse?.contacts ?: emptyList()
    val selectedContacts: List<Contact> get() = contacts.filter { it.phone in selected }
    val account: TargetAccount?
        get() = accounts.getOrNull(accountIndex)
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val writer = ContactWriter(app)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    /** READ_CONTACTS berilgandan keyin chaqiriladi - akkaunt ro'yxatini to'ldiradi. */
    fun loadAccounts() {
        viewModelScope.launch {
            val accounts = withContext(Dispatchers.IO) { writer.availableAccounts() }
            _state.update { it.copy(accounts = accounts) }
        }
    }

    fun loadFile(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            try {
                val app = getApplication<Application>()
                val name = withContext(Dispatchers.IO) { displayName(uri) }
                val parsed = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri).use { input ->
                        requireNotNull(input) { "Faylni ochib bo'lmadi" }
                        XlsxReader.read(input)
                    }
                }
                if (parsed.contacts.isEmpty()) {
                    _state.update {
                        it.copy(
                            busy = false,
                            error = "Bu fayldan birorta telefon raqami topilmadi.\n\n" +
                                "Tekshiring: raqamlar +998901234567 yoki 901234567 " +
                                "ko'rinishida yozilganmi?"
                        )
                    }
                    return@launch
                }
                _state.update {
                    it.copy(
                        step = Step.REVIEW,
                        busy = false,
                        fileName = name,
                        parse = parsed,
                        selected = parsed.contacts.map { c -> c.phone }.toSet(),
                        error = null,
                    )
                }
            } catch (e: ExcelFormatException) {
                _state.update { it.copy(busy = false, error = e.message) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        busy = false,
                        error = "Faylni o'qib bo'lmadi.\n\n${e.javaClass.simpleName}: ${e.message}"
                    )
                }
            }
        }
    }

    private fun displayName(uri: Uri): String {
        val resolver = getApplication<Application>().contentResolver
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) c.getString(idx)?.let { return it }
            }
        }
        return uri.lastPathSegment ?: "fayl"
    }

    fun toggle(phone: String) = _state.update {
        it.copy(selected = if (phone in it.selected) it.selected - phone else it.selected + phone)
    }

    fun selectAll() = _state.update { it.copy(selected = it.contacts.map { c -> c.phone }.toSet()) }

    fun selectNone() = _state.update { it.copy(selected = emptySet()) }

    fun setPrefix(value: String) = _state.update { it.copy(prefix = value) }

    fun setAccount(index: Int) = _state.update { it.copy(accountIndex = index) }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun addContacts() {
        val current = _state.value
        val chosen = current.selectedContacts
        if (chosen.isEmpty()) return
        val account = current.account ?: TargetAccount(null, null, "Telefonda saqlansin")

        viewModelScope.launch {
            _state.update {
                it.copy(step = Step.WORKING, progressDone = 0, progressTotal = chosen.size)
            }
            val result = withContext(Dispatchers.IO) {
                val existing = writer.existingPhoneKeys()
                writer.add(
                    contacts = chosen,
                    prefix = current.prefix,
                    account = account,
                    existingKeys = existing,
                ) { done, total ->
                    _state.update { it.copy(progressDone = done, progressTotal = total) }
                }
            }
            _state.update { it.copy(step = Step.DONE, result = result) }
        }
    }

    /** Natija ekranidan boshiga qaytish - akkauntlar va prefiks saqlanib qoladi. */
    fun startOver() = _state.update {
        UiState(
            accounts = it.accounts,
            accountIndex = it.accountIndex,
            prefix = it.prefix,
        )
    }
}
