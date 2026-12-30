package com.goalpet.finance.domain

import com.goalpet.finance.data.local.AppDatabase
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.data.local.TransactionType
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

enum class AppCurrency(
    val code: String,
    val symbol: String,
    val suffix: Boolean
) {
    VND("VND", "đ", true),
    USD("USD", "$", false),
    EUR("EUR", "€", false),
    JPY("JPY", "¥", false);

    companion object {
        fun fromCode(code: String?): AppCurrency =
            entries.find { it.code == code } ?: VND
    }
}

fun formatMoney(amount: Long, currency: AppCurrency = AppCurrency.VND): String {
    val locale = if (currency == AppCurrency.VND) Locale("vi", "VN") else Locale.US
    val formatted = NumberFormat.getIntegerInstance(locale).format(amount)
    return if (currency.suffix) "$formatted${currency.symbol}" else "${currency.symbol}$formatted"
}

fun formatVnd(amount: Long): String = formatMoney(amount, AppCurrency.VND)

data class SavingsPlan(
    val remainingAmount: Long,
    val daysRemaining: Long,
    val perDay: Long,
    val perWeek: Long,
    val perMonth: Long
)

fun calculateSavingsPlan(
    targetAmount: Long,
    currentBalance: Long,
    deadlineEpochDay: Long?,
    todayEpochDay: Long = LocalDate.now().toEpochDay()
): SavingsPlan? {
    if (deadlineEpochDay == null) return null
    val remaining = (targetAmount - currentBalance).coerceAtLeast(0L)
    val daysLeft = max(1L, deadlineEpochDay - todayEpochDay)
    if (remaining == 0L) {
        return SavingsPlan(0L, daysLeft, 0L, 0L, 0L)
    }
    val perDay = ceil(remaining.toDouble() / daysLeft.toDouble()).toLong()
    val weeksLeft = max(1.0, daysLeft.toDouble() / 7.0)
    val monthsLeft = max(1.0, daysLeft.toDouble() / 30.0)
    val perWeek = ceil(remaining.toDouble() / weeksLeft).toLong()
    val perMonth = ceil(remaining.toDouble() / monthsLeft).toLong()
    return SavingsPlan(
        remainingAmount = remaining,
        daysRemaining = daysLeft,
        perDay = perDay,
        perWeek = perWeek,
        perMonth = perMonth
    )
}

data class PetStageMeta(
    val stage: Int,
    val thresholdPercent: Int,
    val title: String,
    val unlockReward: String,
    val encouragingLine: String
)

fun petStageForPercent(percent: Int): Int = when {
    percent >= 100 -> 4
    percent >= 75 -> 3
    percent >= 50 -> 2
    percent >= 25 -> 1
    else -> 0
}

fun getPetStageMeta(
    species: PetSpecies = PetSpecies.MOCHI,
    stage: Int,
    isEnglish: Boolean = false
): PetStageMeta {
    val safeStage = stage.coerceIn(0, 4)
    return if (isEnglish) {
        listOf(
            PetStageMeta(0, 0, "Acorn Crystal Egg", "Cozy glowing acorn", "Squeak~ I'm napping inside my acorn egg! Make your first deposit to hatch me ✨"),
            PetStageMeta(1, 25, "Baby Seed Hamster", "Sunflower seed", "Squeak! I hatched with my tiny sunflower seed — let's save together 🌻"),
            PetStageMeta(2, 50, "Chubby Coin Hamster", "Warm scarf & star coin", "Halfway there! My cheeks are full of shiny savings for your goal ✨"),
            PetStageMeta(3, 75, "Star-Wing Hamster", "Pastel wings & aurora", "I grew little wings! Only one final stretch to reach your goal 🌟"),
            PetStageMeta(4, 100, "Royal Crown Hamster", "Golden crown & cushion", "100% ACHIEVED! Your savings journey is forever treasured on my royal cushion 👑")
        )[safeStage]
    } else {
        listOf(
            PetStageMeta(0, 0, "Trứng Hạt Dẻ Pha Lê", "Tổ hạt dẻ phát sáng", "Chít chít~ Mình đang cuộn tròn ngủ nè! Nạp khoản đầu tiên để mình nở ra nhé ✨"),
            PetStageMeta(1, 25, "Bé Hamster Hạt Dẻ", "Hạt hướng dương nhỏ", "Chít! Mình nở rồi, cầm hạt hướng dương đồng hành cùng mục tiêu của bạn 🌻"),
            PetStageMeta(2, 50, "Hamster Má Phính", "Khăn choàng & Đồng xu sao", "Đi được nửa chặng đường rồi! Hai má mình giữ đầy xu lấp lánh cho bạn ✨"),
            PetStageMeta(3, 75, "Hamster Cánh Sao", "Đôi cánh & Hào quang", "Mình mọc cánh rồi nè! Chỉ còn một chặng ngắn nữa là chạm đích 🌟"),
            PetStageMeta(4, 100, "Hamster Hoàng Gia", "Vương miện & Đệm kỷ niệm", "CHÚC MỪNG 100%! Mục tiêu hoàn thành xuất sắc — mình sẽ giữ mãi kỷ niệm này 👑")
        )[safeStage]
    }
}

fun getTapLines(
    species: PetSpecies = PetSpecies.MOCHI,
    isEnglish: Boolean = false
): List<String> = if (isEnglish) {
    listOf(
        "Squeak squeak~ My cheeks can hold lots of savings! 🐹",
        "Every small deposit brings your goal closer ✨",
        "So cozy! Pet me again anytime 🌻",
        "You're doing amazing — keep going at your own pace 🌟"
    )
} else {
    listOf(
        "Chít chít~ Má mình còn chứa được nhiều xu lắm! 🐹",
        "Tích tiểu thành đại — mỗi khoản nạp đều đáng quý ✨",
        "Êm quá, vuốt ve mình thêm đi nào! 🌻",
        "Bạn đang làm rất tốt, cứ giữ nhịp của riêng mình nhé 🌟"
    )
}

data class ParsedQuickTransaction(
    val type: TransactionType,
    val amount: Long?,
    val walletId: String,
    val categoryGroup: String,
    val categoryDetail: String,
    val isUncertain: Boolean,
    val note: String
)

private val AMOUNT_REGEX = Regex("""(\d+(?:[.,]\d+)?)\s*(tr|triệu|trieu|k|nghìn|nghin|đ|d)?""", RegexOption.IGNORE_CASE)

fun parseQuickTransaction(rawInput: String): ParsedQuickTransaction? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null
    val lower = trimmed.lowercase(Locale("vi", "VN"))

    val match = AMOUNT_REGEX.find(lower)
    val amount: Long? = match?.let {
        val numberStr = it.groupValues[1].replace(',', '.')
        val base = numberStr.toDoubleOrNull() ?: return@let null
        val unit = it.groupValues[2].lowercase(Locale.ROOT)
        val multiplier = when (unit) {
            "tr", "triệu", "trieu" -> 1_000_000.0
            "k", "nghìn", "nghin" -> 1_000.0
            else -> 1.0
        }
        (base * multiplier).roundToLong().takeIf { v -> v > 0L }
    }

    val isIncome = listOf("lương", "luong", "thưởng", "thuong", "thu nhập", "thu nhap", "freelance")
        .any { lower.contains(it) }

    if (isIncome) {
        val detail = when {
            lower.contains("lương") || lower.contains("luong") -> "Lương"
            lower.contains("thưởng") || lower.contains("thuong") -> "Thưởng"
            lower.contains("freelance") -> "Freelance"
            else -> "Khác"
        }
        return ParsedQuickTransaction(
            type = TransactionType.INCOME,
            amount = amount,
            walletId = AppDatabase.MAIN_WALLET_ID,
            categoryGroup = "Thu nhập",
            categoryDetail = detail,
            isUncertain = amount == null,
            note = trimmed
        )
    }

    val matchedCategory: Pair<String, String>? = when {
        lower.contains("ăn sáng") || lower.contains("an sang") -> "Ăn uống" to "Ăn sáng"
        lower.contains("ăn trưa") || lower.contains("an trua") -> "Ăn uống" to "Ăn trưa"
        lower.contains("ăn tối") || lower.contains("an toi") -> "Ăn uống" to "Ăn tối"
        lower.contains("cà phê") || lower.contains("cafe") || lower.contains("ca phe") -> "Ăn uống" to "Cà phê"
        lower.contains("trà sữa") || lower.contains("tra sua") -> "Ăn uống" to "Trà sữa"
        lower.contains("xăng") || lower.contains("xang") -> "Di chuyển" to "Xăng"
        lower.contains("taxi") || lower.contains("grab") -> "Di chuyển" to "Taxi"
        lower.contains("gửi xe") || lower.contains("gui xe") -> "Di chuyển" to "Gửi xe"
        lower.contains("thuê nhà") || lower.contains("thue nha") -> "Nhà ở" to "Tiền thuê nhà"
        lower.contains("điện") || lower.contains("dien") -> "Nhà ở" to "Điện"
        lower.contains("nước") || lower.contains("nuoc") -> "Nhà ở" to "Nước"
        lower.contains("internet") || lower.contains("wifi") -> "Nhà ở" to "Internet"
        lower.contains("thuốc") || lower.contains("thuoc") -> "Sức khỏe" to "Thuốc"
        lower.contains("khám") || lower.contains("kham") -> "Sức khỏe" to "Khám bệnh"
        lower.contains("sách") || lower.contains("sach") -> "Giáo dục" to "Sách"
        lower.contains("phim") -> "Giải trí" to "Xem phim"
        else -> null
    }

    return ParsedQuickTransaction(
        type = TransactionType.EXPENSE,
        amount = amount,
        walletId = AppDatabase.SPENDING_WALLET_ID,
        categoryGroup = matchedCategory?.first ?: "Ăn uống",
        categoryDetail = matchedCategory?.second ?: "",
        isUncertain = amount == null || matchedCategory == null,
        note = trimmed
    )
}
