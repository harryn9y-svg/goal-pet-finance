package com.goalpet.finance.ui.screens

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.ui.FinanceViewModel
import com.goalpet.finance.ui.components.VirtualPetAvatar
import com.goalpet.finance.ui.i18n.AppLanguage
import com.goalpet.finance.ui.i18n.LocalAppStrings

private const val ALLOWED_BIOMETRICS =
    BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

private tailrec fun android.content.Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is android.content.ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

private fun canUseBiometric(context: android.content.Context): Boolean {
    val manager = BiometricManager.from(context)
    return manager.canAuthenticate(ALLOWED_BIOMETRICS) == BiometricManager.BIOMETRIC_SUCCESS
}

private fun launchBiometricPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    negativeText: String,
    onSuccess: () -> Unit,
    onNegativeButton: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    onError: (String) -> Unit
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                when (errorCode) {
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON -> onNegativeButton?.invoke()
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED -> onCancel?.invoke()
                    else -> onError(errString.toString())
                }
            }
        }
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setNegativeButtonText(negativeText)
        .setAllowedAuthenticators(ALLOWED_BIOMETRICS)
        .build()
    prompt.authenticate(info)
}

@Composable
fun PinLockScreen(
    viewModel: FinanceViewModel
) {
    val s = LocalAppStrings.current
    val language by viewModel.language.collectAsState()
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsState()
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val biometricReady = remember(context, isBiometricEnabled, activity) {
        isBiometricEnabled && activity != null && canUseBiometric(context)
    }

    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val isVi = language == AppLanguage.VI

    fun triggerBiometric() {
        if (activity != null && biometricReady) {
            launchBiometricPrompt(
                activity = activity,
                title = if (isVi) "Mở khóa GoalPet Finance" else "Unlock GoalPet Finance",
                subtitle = if (isVi) "Xác thực vân tay hoặc khuôn mặt để tiếp tục" else "Use fingerprint or face to unlock",
                negativeText = if (isVi) "Dùng mã PIN" else "Use PIN",
                onSuccess = { viewModel.unlockWithBiometric() },
                onError = { err -> errorMsg = err }
            )
        }
    }

    // Auto-prompt biometric once on launch when enabled
    LaunchedEffect(biometricReady) {
        if (biometricReady) {
            triggerBiometric()
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VirtualPetAvatar(species = PetSpecies.MOCHI, stage = 2, size = 96.dp)
                Text(
                    text = "GoalPet Finance",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isVi) "Nhập mã PIN 4 số để mở khóa" else "Enter your 4-digit PIN to unlock",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(8.dp))
                PinDotsRow(length = enteredPin.length)

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PinKeypad(
                    onDigit = { digit ->
                        if (enteredPin.length < 4) {
                            errorMsg = null
                            val next = enteredPin + digit
                            enteredPin = next
                            if (next.length == 4) {
                                if (!viewModel.verifyPinAndUnlock(next)) {
                                    errorMsg = if (isVi) "Mã PIN không đúng, vui lòng thử lại." else "Incorrect PIN, please try again."
                                    enteredPin = ""
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (enteredPin.isNotEmpty()) {
                            enteredPin = enteredPin.dropLast(1)
                            errorMsg = null
                        }
                    },
                    biometricAvailable = biometricReady,
                    onBiometricClick = { triggerBiometric() }
                )

                if (biometricReady) {
                    TextButton(onClick = { triggerBiometric() }) {
                        Text(if (isVi) "🔐 Đăng nhập bằng sinh trắc học" else "🔐 Unlock with Biometrics")
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    viewModel: FinanceViewModel,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val language by viewModel.language.collectAsState()
    val currency by viewModel.currency.collectAsState()
    val isPinEnabled by viewModel.isPinEnabled.collectAsState()
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsState()
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val deviceSupportsBiometric = remember(context) { canUseBiometric(context) }
    val isVi = language == AppLanguage.VI

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showDisablePinDialog by remember { mutableStateOf(false) }
    var showDisableBiometricPinDialog by remember { mutableStateOf(false) }
    var biometricFeedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text(s.back) }
            Text(s.settingsTitle, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(56.dp))
        }

        // Language Section (EN - VI)
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(s.languageSectionTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                    s.languageSectionDesc,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { viewModel.setLanguage(lang) },
                            label = {
                                Text(
                                    text = if (lang == AppLanguage.VI) "🇻🇳 Tiếng Việt" else "🇬🇧 English",
                                    fontWeight = if (language == lang) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Currency Section (VND / USD / EUR / JPY)
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isVi) "Đơn vị tiền tệ" else "Display Currency",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (isVi) "Áp dụng định dạng tiền tệ cho toàn bộ số dư và mục tiêu." else "Applies currency formatting across all balances and goals.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.goalpet.finance.domain.AppCurrency.entries.forEach { curr ->
                        FilterChip(
                            selected = currency == curr,
                            onClick = { viewModel.setCurrency(curr) },
                            label = {
                                Text(
                                    text = "${curr.code} ${curr.symbol}",
                                    fontWeight = if (currency == curr) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Security Section: PIN Lock & Biometric Login
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isVi) "Bảo mật & Đăng nhập" else "Security & App Lock",
                    style = MaterialTheme.typography.titleMedium
                )

                // PIN Toggle Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isVi) "Khóa bằng mã PIN (4 số)" else "4-Digit PIN Lock",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (isVi) "Yêu cầu mã PIN mỗi khi mở ứng dụng" else "Require PIN whenever opening the app",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isPinEnabled,
                        onCheckedChange = { checked ->
                            if (checked) showPinSetupDialog = true else showDisablePinDialog = true
                        }
                    )
                }

                if (isPinEnabled) {
                    OutlinedButton(
                        onClick = { showPinSetupDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isVi) "Đổi mã PIN" else "Change PIN")
                    }
                }

                // Biometric Toggle Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isVi) "Đăng nhập sinh trắc học (Biometric)" else "Biometric Login",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = when {
                                !deviceSupportsBiometric && !isBiometricEnabled ->
                                    if (isVi) "Thiết bị chưa thiết lập vân tay/khuôn mặt" else "No biometric enrolled on this device"
                                !isPinEnabled ->
                                    if (isVi) "Bật mã PIN trước để kích hoạt sinh trắc học" else "Enable PIN lock first to use biometrics"
                                else ->
                                    if (isVi) "Mở khóa nhanh bằng vân tay hoặc khuôn mặt" else "Unlock quickly with fingerprint or face"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isBiometricEnabled,
                        enabled = isPinEnabled && (deviceSupportsBiometric || isBiometricEnabled),
                        onCheckedChange = { enabled ->
                            biometricFeedback = null
                            if (enabled) {
                                if (activity != null && canUseBiometric(context)) {
                                    launchBiometricPrompt(
                                        activity = activity,
                                        title = if (isVi) "Xác thực để bật sinh trắc học" else "Verify to enable Biometric Login",
                                        subtitle = if (isVi) "Xác nhận vân tay hoặc khuôn mặt để kích hoạt" else "Authenticate with fingerprint or face to turn on",
                                        negativeText = if (isVi) "Hủy" else "Cancel",
                                        onSuccess = {
                                            biometricFeedback = null
                                            viewModel.setBiometricEnabled(true)
                                        },
                                        onNegativeButton = {
                                            biometricFeedback = if (isVi) {
                                                "Đã hủy xác thực. Chưa bật đăng nhập sinh trắc học."
                                            } else {
                                                "Verification canceled. Biometric login was not enabled."
                                            }
                                        },
                                        onCancel = {
                                            biometricFeedback = if (isVi) {
                                                "Đã hủy xác thực. Chưa bật đăng nhập sinh trắc học."
                                            } else {
                                                "Verification canceled. Biometric login was not enabled."
                                            }
                                        },
                                        onError = { err ->
                                            biometricFeedback = if (isVi) {
                                                "Xác thực sinh trắc học thất bại: $err"
                                            } else {
                                                "Biometric authentication failed: $err"
                                            }
                                        }
                                    )
                                } else {
                                    biometricFeedback = if (isVi) {
                                        "Thiết bị không hỗ trợ hoặc chưa thiết lập sinh trắc học."
                                    } else {
                                        "Biometric authentication is unavailable on this device."
                                    }
                                }
                            } else {
                                if (activity != null && canUseBiometric(context)) {
                                    launchBiometricPrompt(
                                        activity = activity,
                                        title = if (isVi) "Xác thực để tắt sinh trắc học" else "Verify to disable Biometric Login",
                                        subtitle = if (isVi) "Xác nhận vân tay/khuôn mặt hoặc chọn Dùng mã PIN" else "Authenticate with biometrics or choose Use PIN",
                                        negativeText = if (isVi) "Dùng mã PIN" else "Use PIN",
                                        onSuccess = {
                                            biometricFeedback = null
                                            viewModel.setBiometricEnabled(false)
                                        },
                                        onNegativeButton = {
                                            showDisableBiometricPinDialog = true
                                        },
                                        onCancel = {
                                            biometricFeedback = if (isVi) {
                                                "Đã hủy xác thực. Đăng nhập sinh trắc học vẫn đang bật."
                                            } else {
                                                "Verification canceled. Biometric login remains enabled."
                                            }
                                        },
                                        onError = { err ->
                                            biometricFeedback = if (isVi) {
                                                "Xác thực sinh trắc học thất bại ($err). Vui lòng xác nhận bằng mã PIN."
                                            } else {
                                                "Biometric verification failed ($err). Please verify with your PIN."
                                            }
                                            showDisableBiometricPinDialog = true
                                        }
                                    )
                                } else {
                                    showDisableBiometricPinDialog = true
                                }
                            }
                        }
                    )
                }

                biometricFeedback?.let { feedback ->
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Local-first Privacy Section
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(s.dataPrivacyTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                    s.dataPrivacyDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // App Info
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(s.appInfoTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (isVi) "Phiên bản: GoalPet Finance v0.2.0 (MVP)" else "Version: GoalPet Finance v0.2.0 (MVP)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            isVi = isVi,
            onDismiss = { showPinSetupDialog = false },
            onPinConfirmed = { pin ->
                viewModel.saveNewPin(pin)
                showPinSetupDialog = false
            }
        )
    }

    if (showDisablePinDialog) {
        PinVerifyDialog(
            title = if (isVi) "Nhập PIN hiện tại để tắt khóa" else "Enter current PIN to disable",
            isVi = isVi,
            onDismiss = { showDisablePinDialog = false },
            onVerify = { pin ->
                val ok = viewModel.disablePinWithVerification(pin)
                if (ok) {
                    biometricFeedback = null
                    showDisablePinDialog = false
                }
                ok
            }
        )
    }

    if (showDisableBiometricPinDialog) {
        PinVerifyDialog(
            title = if (isVi) "Nhập mã PIN để tắt sinh trắc học" else "Enter PIN to disable Biometric Login",
            isVi = isVi,
            onDismiss = {
                showDisableBiometricPinDialog = false
                biometricFeedback = if (isVi) {
                    "Đã hủy xác thực. Đăng nhập sinh trắc học vẫn đang bật."
                } else {
                    "Verification canceled. Biometric login remains enabled."
                }
            },
            onVerify = { pin ->
                val ok = viewModel.verifyPin(pin)
                if (ok) {
                    biometricFeedback = null
                    viewModel.setBiometricEnabled(false)
                    showDisableBiometricPinDialog = false
                }
                ok
            }
        )
    }
}

@Composable
private fun PinSetupDialog(
    isVi: Boolean,
    onDismiss: () -> Unit,
    onPinConfirmed: (String) -> Unit
) {
    var step by remember { mutableStateOf(1) }
    var firstPin by remember { mutableStateOf("") }
    var currentInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (step == 1) {
                    if (isVi) "Tạo mã PIN 4 số" else "Create 4-Digit PIN"
                } else {
                    if (isVi) "Xác nhận lại mã PIN" else "Confirm Your PIN"
                }
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PinDotsRow(length = currentInput.length)
                error?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                }
                PinKeypad(
                    onDigit = { digit ->
                        if (currentInput.length < 4) {
                            error = null
                            val next = currentInput + digit
                            currentInput = next
                            if (next.length == 4) {
                                if (step == 1) {
                                    firstPin = next
                                    currentInput = ""
                                    step = 2
                                } else {
                                    if (next == firstPin) {
                                        onPinConfirmed(next)
                                    } else {
                                        error = if (isVi) "Mã PIN không khớp, hãy nhập lại." else "PINs do not match. Try again."
                                        currentInput = ""
                                    }
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (currentInput.isNotEmpty()) currentInput = currentInput.dropLast(1)
                    },
                    biometricAvailable = false,
                    onBiometricClick = {}
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isVi) "Hủy" else "Cancel")
            }
        }
    )
}

@Composable
private fun PinVerifyDialog(
    title: String,
    isVi: Boolean,
    onDismiss: () -> Unit,
    onVerify: (String) -> Boolean
) {
    var currentInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PinDotsRow(length = currentInput.length)
                error?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                }
                PinKeypad(
                    onDigit = { digit ->
                        if (currentInput.length < 4) {
                            error = null
                            val next = currentInput + digit
                            currentInput = next
                            if (next.length == 4) {
                                if (!onVerify(next)) {
                                    error = if (isVi) "Mã PIN không đúng." else "Incorrect PIN."
                                    currentInput = ""
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (currentInput.isNotEmpty()) currentInput = currentInput.dropLast(1)
                    },
                    biometricAvailable = false,
                    onBiometricClick = {}
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isVi) "Hủy" else "Cancel")
            }
        }
    )
}

@Composable
private fun PinDotsRow(length: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(4) { idx ->
            val filled = idx < length
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(
                        if (filled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
private fun PinKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    biometricAvailable: Boolean,
    onBiometricClick: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(if (biometricAvailable) "BIO" else "", "0", "DEL")
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                row.forEach { key ->
                    if (key.isEmpty()) {
                        Spacer(Modifier.size(62.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .clickable {
                                    when (key) {
                                        "DEL" -> onBackspace()
                                        "BIO" -> onBiometricClick()
                                        else -> onDigit(key)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (key) {
                                    "DEL" -> "⌫"
                                    "BIO" -> "👆"
                                    else -> key
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
