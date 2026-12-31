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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.goalpet.finance.data.AppPreferences
import com.goalpet.finance.data.AppThemeMode
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.ui.FinanceViewModel
import com.goalpet.finance.ui.components.VirtualPetAvatar
import com.goalpet.finance.ui.i18n.AppLanguage
import com.goalpet.finance.ui.i18n.LocalAppStrings
import kotlinx.coroutines.delay

private const val ALLOWED_BIOMETRICS =
    BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

data class PinVerifyOutcome(
    val success: Boolean,
    val lockoutSeconds: Int = 0
)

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
    viewModel: FinanceViewModel,
    initialLockoutSeconds: Int = 0,
    onVerifyPinWithRateLimit: ((String) -> PinVerifyOutcome)? = null,
    onVerifyRecoveryCode: ((String) -> Boolean)? = null,
    onResetPinWithRecoveryCode: ((rawCode: String, newPin: String) -> String?)? = null,
    onForgotPinResetData: () -> Unit = {}
) {
    val language by viewModel.language.collectAsState()
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsState()
    val context = LocalContext.current
    val prefs = remember(context) { AppPreferences(context) }
    val activity = remember(context) { context.findFragmentActivity() }
    val biometricReady = remember(context, isBiometricEnabled, activity) {
        isBiometricEnabled && activity != null && canUseBiometric(context)
    }

    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember {
        mutableIntStateOf(maxOf(initialLockoutSeconds, prefs.getLockoutRemainingSeconds()))
    }
    var showForgotPinOptions by remember { mutableStateOf(false) }
    var showRecoverWithCode by remember { mutableStateOf(false) }
    var showEmergencyReset by remember { mutableStateOf(false) }
    var rotatedRecoveryCode by remember { mutableStateOf<String?>(null) }

    val isVi = language == AppLanguage.VI

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1_000L)
            lockoutSeconds = prefs.getLockoutRemainingSeconds()
            if (lockoutSeconds == 0) {
                errorMsg = null
            }
        }
    }

    fun triggerBiometric() {
        if (activity != null && biometricReady && lockoutSeconds == 0) {
            launchBiometricPrompt(
                activity = activity,
                title = if (isVi) "Mở khóa GoalPet Finance" else "Unlock GoalPet Finance",
                subtitle = if (isVi) "Xác thực vân tay hoặc khuôn mặt để tiếp tục" else "Use fingerprint or face to unlock",
                negativeText = if (isVi) "Dùng mã PIN" else "Use PIN",
                onSuccess = {
                    prefs.resetFailedPinAttempts()
                    viewModel.unlockWithBiometric()
                },
                onError = { err -> errorMsg = err }
            )
        }
    }

    // Auto-prompt biometric once on launch when enabled and not locked out
    LaunchedEffect(biometricReady) {
        if (biometricReady && lockoutSeconds == 0) {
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

                if (lockoutSeconds > 0) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isVi) {
                                "⏳ Quá nhiều lần nhập sai. Vui lòng thử lại sau ${lockoutSeconds} giây."
                            } else {
                                "⏳ Too many failed attempts. Try again in ${lockoutSeconds}s."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                } else if (errorMsg != null) {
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PinKeypad(
                    onDigit = { digit ->
                        if (lockoutSeconds > 0) return@PinKeypad
                        if (enteredPin.length < 4) {
                            errorMsg = null
                            val next = enteredPin + digit
                            enteredPin = next
                            if (next.length == 4) {
                                val outcome = if (onVerifyPinWithRateLimit != null) {
                                    onVerifyPinWithRateLimit(next)
                                } else {
                                    if (viewModel.verifyPinAndUnlock(next)) {
                                        prefs.resetFailedPinAttempts()
                                        PinVerifyOutcome(success = true, lockoutSeconds = 0)
                                    } else {
                                        val lockoutUntil = prefs.recordFailedPinAttempt()
                                        val remaining = if (lockoutUntil > 0L) {
                                            prefs.getLockoutRemainingSeconds()
                                        } else {
                                            0
                                        }
                                        PinVerifyOutcome(success = false, lockoutSeconds = remaining)
                                    }
                                }
                                if (!outcome.success) {
                                    enteredPin = ""
                                    if (outcome.lockoutSeconds > 0) {
                                        lockoutSeconds = outcome.lockoutSeconds
                                        errorMsg = null
                                    } else {
                                        errorMsg = if (isVi) {
                                            "Mã PIN không đúng, vui lòng thử lại."
                                        } else {
                                            "Incorrect PIN, please try again."
                                        }
                                    }
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (lockoutSeconds > 0) return@PinKeypad
                        if (enteredPin.isNotEmpty()) {
                            enteredPin = enteredPin.dropLast(1)
                            errorMsg = null
                        }
                    },
                    biometricAvailable = biometricReady && lockoutSeconds == 0,
                    onBiometricClick = { triggerBiometric() },
                    enabled = lockoutSeconds == 0
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (biometricReady && lockoutSeconds == 0) {
                        TextButton(onClick = { triggerBiometric() }) {
                            Text(if (isVi) "🔐 Sinh trắc học" else "🔐 Biometrics")
                        }
                    }
                    TextButton(onClick = { showForgotPinOptions = true }) {
                        Text(if (isVi) "Quên mã PIN?" else "Forgot PIN?")
                    }
                }
            }
        }
    }

    if (showForgotPinOptions) {
        ForgotPinOptionsDialog(
            isVi = isVi,
            onDismiss = { showForgotPinOptions = false },
            onSelectRecoverWithCode = {
                showForgotPinOptions = false
                showRecoverWithCode = true
            },
            onSelectEmergencyReset = {
                showForgotPinOptions = false
                showEmergencyReset = true
            }
        )
    }

    if (showRecoverWithCode) {
        RecoverWithCodeDialog(
            isVi = isVi,
            onDismiss = { showRecoverWithCode = false },
            onVerifyCode = { rawCode ->
                onVerifyRecoveryCode?.invoke(rawCode) ?: prefs.verifyRecoveryCode(rawCode)
            },
            onResetPin = { rawCode, newPin ->
                val newRecoveryCode = if (onResetPinWithRecoveryCode != null) {
                    onResetPinWithRecoveryCode(rawCode, newPin)
                } else {
                    if (prefs.verifyRecoveryCode(rawCode)) {
                        prefs.savePinWithRecovery(newPin)
                    } else {
                        null
                    }
                }
                if (newRecoveryCode != null) {
                    showRecoverWithCode = false
                    lockoutSeconds = 0
                    errorMsg = null
                    rotatedRecoveryCode = newRecoveryCode
                }
                newRecoveryCode != null
            }
        )
    }

    if (showEmergencyReset) {
        EmergencyWipeResetDialog(
            isVi = isVi,
            onDismiss = { showEmergencyReset = false },
            onConfirmReset = {
                showEmergencyReset = false
                onForgotPinResetData()
            }
        )
    }

    rotatedRecoveryCode?.let { code ->
        RecoveryCodeDialog(
            recoveryCode = code,
            isVi = isVi,
            onConfirmSaved = {
                rotatedRecoveryCode = null
                viewModel.unlockWithBiometric()
            }
        )
    }
}

@Composable
fun SettingsScreen(
    viewModel: FinanceViewModel,
    onBack: () -> Unit,
    themeMode: AppThemeMode? = null,
    onThemeModeChange: ((AppThemeMode) -> Unit)? = null,
    visualStyle: com.goalpet.finance.data.AppVisualStyle? = null,
    onVisualStyleChange: ((com.goalpet.finance.data.AppVisualStyle) -> Unit)? = null,
    onSavePinWithRecovery: ((String) -> String)? = null,
    onRegenerateRecoveryCode: (() -> String)? = null,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onOpenCategories: () -> Unit = {},
    onOpenRecurring: () -> Unit = {},
    onOpenBudgets: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val language by viewModel.language.collectAsState()
    val currency by viewModel.currency.collectAsState()
    val isPinEnabled by viewModel.isPinEnabled.collectAsState()
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsState()
    val context = LocalContext.current
    val prefs = remember(context) { AppPreferences(context) }
    val activity = remember(context) { context.findFragmentActivity() }
    val deviceSupportsBiometric = remember(context) { canUseBiometric(context) }
    val isVi = language == AppLanguage.VI

    var localThemeMode by remember { mutableStateOf(prefs.getThemeMode()) }
    val activeThemeMode = themeMode ?: localThemeMode
    var localVisualStyle by remember { mutableStateOf(prefs.getVisualStyle()) }
    val activeVisualStyle = visualStyle ?: localVisualStyle

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showDisablePinDialog by remember { mutableStateOf(false) }
    var showDisableBiometricPinDialog by remember { mutableStateOf(false) }
    var showRegenerateRecoveryPinDialog by remember { mutableStateOf(false) }
    var generatedRecoveryCode by remember { mutableStateOf<String?>(null) }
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

        // Theme Mode Section (System / Light / Dark)
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isVi) "Giao diện hiển thị" else "Appearance Theme",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (isVi) "Chọn chế độ sáng, tối hoặc theo hệ thống." else "Choose Light, Dark, or follow system appearance.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                            AppThemeMode.SYSTEM -> if (isVi) "⚙️ Hệ thống" else "⚙️ System"
                            AppThemeMode.LIGHT -> if (isVi) "☀️ Sáng" else "☀️ Light"
                            AppThemeMode.DARK -> if (isVi) "🌙 Tối" else "🌙 Dark"
                        }
                        FilterChip(
                            selected = activeThemeMode == mode,
                            onClick = {
                                localThemeMode = mode
                                if (onThemeModeChange != null) {
                                    onThemeModeChange(mode)
                                } else {
                                    prefs.setThemeMode(mode)
                                }
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (activeThemeMode == mode) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Visual Style / Skin Picker (Calm Sage / Obsidian Luxury / Warm Neo-Bento)
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isVi) "Phong cách giao diện & Icon" else "App Style & Icon Theme",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (isVi) "Bộ icon và màu sắc tự động đồng bộ theo phong cách bạn chọn." else "UI icons and palette automatically adapt to your selected style.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        com.goalpet.finance.data.AppVisualStyle.CALM_SAGE to "Sage",
                        com.goalpet.finance.data.AppVisualStyle.OBSIDIAN_LUXURY to "Obsidian",
                        com.goalpet.finance.data.AppVisualStyle.WARM_BENTO to "Neo-Bento"
                    ).forEach { (styleOpt, label) ->
                        FilterChip(
                            selected = activeVisualStyle == styleOpt,
                            onClick = {
                                if (onVisualStyleChange != null) {
                                    onVisualStyleChange(styleOpt)
                                } else {
                                    localVisualStyle = styleOpt
                                    prefs.setVisualStyle(styleOpt)
                                }
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (activeVisualStyle == styleOpt) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1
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

        // Financial Tools Quick Links (Categories / Recurring / Budgets)
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isVi) "Công cụ quản lý tài chính" else "Financial Tools",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedButton(
                    onClick = onOpenCategories,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isVi) "🗂️ Quản lý danh mục thu chi" else "🗂️ Manage Categories")
                }
                OutlinedButton(
                    onClick = onOpenRecurring,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isVi) "🔁 Giao dịch định kỳ" else "🔁 Recurring Transactions")
                }
                OutlinedButton(
                    onClick = onOpenBudgets,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isVi) "📊 Ngân sách tháng" else "📊 Monthly Budgets")
                }
            }
        }

        // Security Section: PIN Lock, Recovery Code & Biometric Login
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

                    OutlinedButton(
                        onClick = { showRegenerateRecoveryPinDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isVi) "🔑 Tạo mã khôi phục mới" else "🔑 Regenerate Recovery Code")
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

        // Local Backup & Restore Section (JSON)
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isVi) "Sao lưu & Khôi phục cục bộ" else "Local Backup & Restore",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (isVi) {
                        "Xuất hoặc nhập toàn bộ ví, mục tiêu và giao dịch dưới dạng tệp JSON trên thiết bị."
                    } else {
                        "Export or import all wallets, goals, and transactions as a local JSON file."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onExportBackup,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isVi) "📤 Xuất JSON" else "📤 Export JSON")
                    }
                    OutlinedButton(
                        onClick = onImportBackup,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isVi) "📥 Nhập JSON" else "📥 Import JSON")
                    }
                }
            }
        }

        // Quick Data Reset Section
        var showResetWalletsDialog by remember { mutableStateOf(false) }
        var showWipeAllDialog by remember { mutableStateOf(false) }

        Card(shape = RoundedCornerShape(18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isVi) "Đặt lại dữ liệu nhanh" else "Quick Data Reset",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (isVi) {
                        "Xóa nhanh lịch sử giao dịch và đưa số dư ví về 0đ, hoặc đặt lại toàn bộ ứng dụng như mới."
                    } else {
                        "Quickly clear transactions and zero all wallet balances, or wipe all local data back to defaults."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { showResetWalletsDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (isVi) "🧹 Đưa số dư ví về 0đ & xóa giao dịch"
                        else "🧹 Zero all wallets & clear transactions"
                    )
                }
                OutlinedButton(
                    onClick = { showWipeAllDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(
                        if (isVi) "⚠️ Xóa toàn bộ dữ liệu (Đặt lại như mới)"
                        else "⚠️ Wipe all local data (Factory reset)"
                    )
                }
            }
        }

        if (showResetWalletsDialog) {
            AlertDialog(
                onDismissRequest = { showResetWalletsDialog = false },
                title = {
                    Text(if (isVi) "Đưa ví về 0đ & xóa giao dịch?" else "Zero wallets & clear transactions?")
                },
                text = {
                    Text(
                        if (isVi) {
                            "Toàn bộ lịch sử giao dịch sẽ bị xóa và số dư tất cả các ví sẽ về 0đ. Danh mục, ví tùy chỉnh, mục tiêu và cài đặt của bạn vẫn được giữ nguyên."
                        } else {
                            "All transactions will be deleted and all wallet balances will be set to 0. Your custom categories, wallets, goals, and settings will be preserved."
                        }
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showResetWalletsDialog = false
                            viewModel.resetWalletsAndTransactions()
                        }
                    ) {
                        Text(if (isVi) "Xác nhận xóa" else "Confirm")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetWalletsDialog = false }) {
                        Text(if (isVi) "Hủy" else "Cancel")
                    }
                }
            )
        }

        if (showWipeAllDialog) {
            AlertDialog(
                onDismissRequest = { showWipeAllDialog = false },
                title = {
                    Text(if (isVi) "Xóa toàn bộ dữ liệu?" else "Wipe all local data?")
                },
                text = {
                    Text(
                        if (isVi) {
                            "Xóa sạch tất cả ví tùy chỉnh, mục tiêu, giao dịch, hạn mức và danh mục tự tạo, đưa ứng dụng về trạng thái mặc định ban đầu. Không thể hoàn tác."
                        } else {
                            "Permanently delete all custom wallets, goals, transactions, budgets, and custom categories, restoring default state. This cannot be undone."
                        }
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showWipeAllDialog = false
                            viewModel.resetAllLocalData()
                        },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text(if (isVi) "Xóa toàn bộ" else "Wipe all")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showWipeAllDialog = false }) {
                        Text(if (isVi) "Hủy" else "Cancel")
                    }
                }
            )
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
                    text = s.appVersionLabel,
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
                showPinSetupDialog = false
                val code = if (onSavePinWithRecovery != null) {
                    onSavePinWithRecovery(pin)
                } else {
                    viewModel.saveNewPin(pin)
                    prefs.regenerateRecoveryCode()
                }
                generatedRecoveryCode = code
            }
        )
    }

    if (showRegenerateRecoveryPinDialog) {
        PinVerifyDialog(
            title = if (isVi) "Nhập PIN để tạo mã khôi phục mới" else "Enter PIN to regenerate recovery code",
            isVi = isVi,
            onDismiss = { showRegenerateRecoveryPinDialog = false },
            onVerify = { pin ->
                val ok = viewModel.verifyPin(pin)
                if (ok) {
                    showRegenerateRecoveryPinDialog = false
                    generatedRecoveryCode = onRegenerateRecoveryCode?.invoke()
                        ?: prefs.regenerateRecoveryCode()
                }
                ok
            }
        )
    }

    generatedRecoveryCode?.let { code ->
        RecoveryCodeDialog(
            recoveryCode = code,
            isVi = isVi,
            onConfirmSaved = { generatedRecoveryCode = null }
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
fun RecoveryCodeDialog(
    recoveryCode: String,
    isVi: Boolean,
    onConfirmSaved: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var confirmedSaved by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {},
        title = {
            Text(if (isVi) "🔑 Mã khôi phục của bạn" else "🔑 Your Recovery Code")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isVi) {
                        "Hãy lưu mã này ở nơi an toàn. Mã chỉ hiển thị một lần duy nhất và dùng để đặt lại PIN nếu bạn quên."
                    } else {
                        "Save this code in a safe place. It is shown only once and lets you reset your PIN if you forget it."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = recoveryCode,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = 1.5.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp, horizontal = 12.dp)
                    )
                }

                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(recoveryCode))
                        copied = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (copied) {
                            if (isVi) "✓ Đã sao chép mã" else "✓ Code Copied"
                        } else {
                            if (isVi) "📋 Sao chép mã khôi phục" else "📋 Copy Recovery Code"
                        }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { confirmedSaved = !confirmedSaved }
                ) {
                    Checkbox(
                        checked = confirmedSaved,
                        onCheckedChange = { confirmedSaved = it }
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isVi) "Tôi đã lưu mã khôi phục" else "I have saved this recovery code",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmSaved,
                enabled = confirmedSaved
            ) {
                Text(if (isVi) "Hoàn tất" else "Done")
            }
        }
    )
}

@Composable
fun ForgotPinOptionsDialog(
    isVi: Boolean,
    onDismiss: () -> Unit,
    onSelectRecoverWithCode: () -> Unit,
    onSelectEmergencyReset: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isVi) "Quên mã PIN?" else "Forgot PIN?")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isVi) {
                        "Chọn cách khôi phục quyền truy cập vào GoalPet Finance:"
                    } else {
                        "Choose how you would like to regain access to GoalPet Finance:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onSelectRecoverWithCode,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isVi) "🔑 Khôi phục bằng mã dự phòng" else "🔑 Recover with Recovery Code")
                }

                OutlinedButton(
                    onClick = onSelectEmergencyReset,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(if (isVi) "⚠️ Đặt lại khẩn cấp (Xóa dữ liệu)" else "⚠️ Emergency Reset (Wipe Data)")
                }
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
fun RecoverWithCodeDialog(
    isVi: Boolean,
    onDismiss: () -> Unit,
    onVerifyCode: (String) -> Boolean,
    onResetPin: (rawCode: String, newPin: String) -> Boolean
) {
    var step by remember { mutableIntStateOf(1) } // 1 = enter code, 2 = new PIN, 3 = confirm new PIN
    var rawCode by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var currentPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (step) {
                    1 -> if (isVi) "Nhập mã khôi phục" else "Enter Recovery Code"
                    2 -> if (isVi) "Tạo mã PIN mới" else "Create New 4-Digit PIN"
                    else -> if (isVi) "Xác nhận mã PIN mới" else "Confirm New PIN"
                }
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (step == 1) {
                    Text(
                        text = if (isVi) {
                            "Nhập mã khôi phục 12 ký tự (dạng XXXX-XXXX-XXXX) để đặt lại mã PIN mà không mất dữ liệu."
                        } else {
                            "Enter your 12-character recovery code (XXXX-XXXX-XXXX) to reset your PIN without losing data."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = rawCode,
                        onValueChange = {
                            rawCode = it
                            error = null
                        },
                        label = { Text(if (isVi) "Mã khôi phục" else "Recovery Code") },
                        placeholder = { Text("XXXX-XXXX-XXXX") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    error?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    PinDotsRow(length = currentPin.length)
                    error?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }
                    PinKeypad(
                        onDigit = { digit ->
                            if (currentPin.length < 4) {
                                error = null
                                val next = currentPin + digit
                                currentPin = next
                                if (next.length == 4) {
                                    if (step == 2) {
                                        firstPin = next
                                        currentPin = ""
                                        step = 3
                                    } else {
                                        if (next == firstPin) {
                                            if (!onResetPin(rawCode, next)) {
                                                error = if (isVi) {
                                                    "Không thể đặt lại mã PIN. Vui lòng thử lại."
                                                } else {
                                                    "Could not reset PIN. Please try again."
                                                }
                                                currentPin = ""
                                            }
                                        } else {
                                            error = if (isVi) "Mã PIN không khớp, hãy nhập lại." else "PINs do not match. Try again."
                                            currentPin = ""
                                        }
                                    }
                                }
                            }
                        },
                        onBackspace = {
                            if (currentPin.isNotEmpty()) currentPin = currentPin.dropLast(1)
                        },
                        biometricAvailable = false,
                        onBiometricClick = {}
                    )
                }
            }
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = {
                        if (onVerifyCode(rawCode)) {
                            error = null
                            step = 2
                        } else {
                            error = if (isVi) "Mã khôi phục không hợp lệ." else "Invalid recovery code."
                        }
                    }
                ) {
                    Text(if (isVi) "Tiếp tục" else "Continue")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isVi) "Hủy" else "Cancel")
            }
        }
    )
}

@Composable
fun EmergencyWipeResetDialog(
    isVi: Boolean,
    onDismiss: () -> Unit,
    onConfirmReset: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var confirmationText by remember { mutableStateOf("") }
    val canWipe = confirmationText.trim() == "RESET"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (step == 1) {
                    if (isVi) "⚠️ Cảnh báo xóa toàn bộ dữ liệu" else "⚠️ Emergency Wipe Warning"
                } else {
                    if (isVi) "Xác nhận đặt lại khẩn cấp" else "Confirm Emergency Reset"
                },
                color = MaterialTheme.colorScheme.error
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (step == 1) {
                    Text(
                        text = if (isVi) {
                            "Hành động này sẽ XÓA VĨNH VIỄN toàn bộ ví, mục tiêu, giao dịch, thú cưng và mã PIN trên thiết bị này. Không thể hoàn tác."
                        } else {
                            "This will PERMANENTLY DELETE all wallets, goals, transactions, pets, and PIN settings on this device. This action cannot be undone."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        text = if (isVi) {
                            "Nhập chính xác chữ RESET vào ô bên dưới để xác nhận xóa toàn bộ dữ liệu và gỡ khóa PIN:"
                        } else {
                            "Type RESET exactly below to confirm wiping all local data and clearing the PIN lock:"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = confirmationText,
                        onValueChange = { confirmationText = it },
                        label = { Text("RESET") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = { step = 2 },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(if (isVi) "Tiếp tục" else "Continue")
                }
            } else {
                Button(
                    onClick = onConfirmReset,
                    enabled = canWipe,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(if (isVi) "Xóa toàn bộ & Đặt lại" else "Wipe All & Reset")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isVi) "Hủy" else "Cancel")
            }
        }
    )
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
    onBiometricClick: () -> Unit,
    enabled: Boolean = true
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(if (biometricAvailable) "BIO" else "", "0", "DEL")
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.alpha(if (enabled) 1f else 0.45f)
    ) {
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
                                .clickable(enabled = enabled) {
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
