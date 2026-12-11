package uz.excelkontakt.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import uz.excelkontakt.app.ui.AppTheme
import uz.excelkontakt.app.ui.DoneScreen
import uz.excelkontakt.app.ui.ErrorDialog
import uz.excelkontakt.app.ui.MainViewModel
import uz.excelkontakt.app.ui.PermissionScreen
import uz.excelkontakt.app.ui.PickScreen
import uz.excelkontakt.app.ui.ReviewScreen
import uz.excelkontakt.app.ui.Step
import uz.excelkontakt.app.ui.WorkingScreen

private val REQUIRED_PERMISSIONS = arrayOf(
    Manifest.permission.READ_CONTACTS,
    Manifest.permission.WRITE_CONTACTS,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val incoming = incomingFileUri(intent)
        setContent {
            AppTheme { AppRoot(incomingFile = incoming) }
        }
    }
}

/** Telegram/fayl menejeridan "Ochish" yoki "Ulashish" orqali kelgan fayl. */
private fun incomingFileUri(intent: Intent?): Uri? = when (intent?.action) {
    Intent.ACTION_VIEW -> intent.data
    Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
    else -> null
}

@Composable
fun AppRoot(incomingFile: Uri? = null, vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()

    var granted by remember { mutableStateOf(hasPermissions(context)) }
    var deniedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val allGranted = REQUIRED_PERMISSIONS.all { result[it] == true }
        granted = allGranted
        if (!allGranted) deniedOnce = true
    }

    LaunchedEffect(granted) {
        if (granted) vm.loadAccounts()
    }

    // Tashqaridan kelgan faylni ruxsat berilgandan keyin bir marta ochamiz
    var incomingHandled by remember { mutableStateOf(false) }
    LaunchedEffect(granted, incomingFile) {
        if (granted && incomingFile != null && !incomingHandled) {
            incomingHandled = true
            vm.loadFile(incomingFile)
        }
    }

    // Foydalanuvchi "Sozlamalarni ochish" orqali ruxsat berib qaytsa, ilova buni
    // o'zi sezishi kerak - aks holda qayta ishga tushirmaguncha ruxsat ekranida qolib ketadi.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !granted) {
                granted = hasPermissions(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Har qanday fayl ko'rinsin: ba'zi fayl menejerlari .xlsx ning MIME turini
    // noto'g'ri beradi va filtr qo'ysak fayl "kulrang" bo'lib tanlanmay qoladi.
    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? -> uri?.let { vm.loadFile(it) } }

    if (!granted) {
        PermissionScreen(
            deniedOnce = deniedOnce,
            onRequest = { permissionLauncher.launch(REQUIRED_PERMISSIONS) },
            onOpenSettings = { openAppSettings(context) },
        )
        return
    }

    when (state.step) {
        Step.PICK -> PickScreen(
            busy = state.busy,
            onPick = { fileLauncher.launch(arrayOf("*/*")) },
        )

        Step.REVIEW -> ReviewScreen(
            state = state,
            onToggle = vm::toggle,
            onSelectAll = vm::selectAll,
            onSelectNone = vm::selectNone,
            onPrefixChange = vm::setPrefix,
            onAccountChange = vm::setAccount,
            onAdd = vm::addContacts,
            onBack = vm::startOver,
        )

        Step.WORKING -> WorkingScreen(
            done = state.progressDone,
            total = state.progressTotal,
        )

        Step.DONE -> DoneScreen(
            result = state.result ?: return,
            noPhoneCount = state.parse?.noPhoneNames?.size ?: 0,
            onStartOver = vm::startOver,
        )
    }

    state.error?.let { message ->
        ErrorDialog(message = message, onDismiss = vm::dismissError)
    }
}

private fun hasPermissions(context: Context): Boolean = REQUIRED_PERMISSIONS.all {
    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
}

private fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
