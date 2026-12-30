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
    species: PetSpecies,
    stage: Int,
    isEnglish: Boolean = false
): PetStageMeta {
    val safeStage = stage.coerceIn(0, 4)
    if (isEnglish) {
        return when (species) {
            PetSpecies.MOCHI -> listOf(
                PetStageMeta(0, 0, "Cloud Egg", "Cozy cloud nest", "I'm napping inside my egg! Make your first deposit to wake me up ✨"),
                PetStageMeta(1, 25, "Baby Mochi", "Tiny green sprout", "Meow~ I hatched! Thank you for starting your savings journey 💚"),
                PetStageMeta(2, 50, "Lively Mochi", "Warm knitted scarf", "Halfway there already! This new scarf feels so cozy ✨"),
                PetStageMeta(3, 75, "Radiant Mochi", "Star wings & aura", "Almost at the finish line! I can feel your dedication shining 🌟"),
                PetStageMeta(4, 100, "Legendary Mochi", "Commemorative crown", "CONGRATS! 100% reached — I'll treasure this milestone forever 👑")
            )[safeStage]

            PetSpecies.KITSUNE -> listOf(
                PetStageMeta(0, 0, "Blossom Egg", "Soft lantern glow", "Sakura petals are swirling around my egg... Can't wait to meet you 🌸"),
                PetStageMeta(1, 25, "Playful Kitsune", "Blossom ear sprout", "Yip! I'm awake — let's take steady steps toward your goal together 🌸"),
                PetStageMeta(2, 50, "Wandering Kitsune", "Sakura scarf", "50% already! Your goal gets closer every single day ✨"),
                PetStageMeta(3, 75, "Luminous Kitsune", "Blossom wings & aura", "Look, my tail is glowing! Just one final stretch to go 🌟"),
                PetStageMeta(4, 100, "Shrine Kitsune", "Golden crown", "100% COMPLETE! Enjoy the reward you worked so hard for 👑")
            )[safeStage]

            PetSpecies.POKO -> listOf(
                PetStageMeta(0, 0, "Crystal Egg", "Calm jade pond", "Slow and steady — every strong goal begins with the very first step 🛡️"),
                PetStageMeta(1, 25, "Little Poko", "Shimmering jade shell", "Hello! My little shell is already getting stronger 💚"),
                PetStageMeta(2, 50, "Steady Poko", "Crystal sea scarf", "Halfway with peace of mind! You're doing wonderfully 💎"),
                PetStageMeta(3, 75, "Guardian Poko", "Jade wings & halo", "75% reached! My jade shell glows to protect your calm progress ✨"),
                PetStageMeta(4, 100, "Grand Guardian Poko", "Crystal Crown", "100% ACHIEVED! Your patience and consistency truly paid off 👑")
            )[safeStage]
        }
    }
    return when (species) {
        PetSpecies.MOCHI -> listOf(
            PetStageMeta(0, 0, "Trứng Mây", "Tổ mây ấm áp", "Mình đang ngủ trong trứng nè! Nạp khoản đầu tiên để mình thức dậy nhé ✨"),
            PetStageMeta(1, 25, "Mochi Sơ Sinh", "Mầm lá xanh", "Meo~ Mình nở rồi! Cảm ơn bạn đã khởi đầu hành trình tiết kiệm 💚"),
            PetStageMeta(2, 50, "Mochi Năng Động", "Khăn choàng ấm", "Đi được nửa chặng đường rồi! Khăn mới ấm quá đi thôi ✨"),
            PetStageMeta(3, 75, "Mochi Hào Quang", "Cánh sao & Hào quang", "Sắp chạm đích rồi! Mình cảm nhận được năng lượng tỏa sáng 🌟"),
            PetStageMeta(4, 100, "Mochi Huyền Thoại", "Vương miện kỷ niệm", "CHÚC MỪNG! Mục tiêu đạt 100% — mình sẽ giữ mãi kỷ niệm này 👑")
        )[safeStage]

        PetSpecies.KITSUNE -> listOf(
            PetStageMeta(0, 0, "Trứng Hoa Đào", "Ánh đèn lồng nhỏ", "Cánh hoa đào đang xoay quanh trứng... Hẹn sớm gặp bạn nhé 🌸"),
            PetStageMeta(1, 25, "Cáo Con Tinh Nghịch", "Mầm hoa cài tai", "Yip! Mình nở rồi, cùng tiến bước về phía mục tiêu nào 🌸"),
            PetStageMeta(2, 50, "Cáo Lữ Hành", "Khăn Sakura ấm", "50% rồi! Mục tiêu đang tiến gần từng ngày đó ✨"),
            PetStageMeta(3, 75, "Cáo Linh Quang", "Cánh & Hào quang đào", "Đuôi mình phát sáng rồi này! Chỉ còn một chặng cuối nữa thôi 🌟"),
            PetStageMeta(4, 100, "Cáo Đền Thần", "Vương miện vàng", "100% RỒI! Tận hưởng thành quả xứng đáng của bạn nhé 👑")
        )[safeStage]

        PetSpecies.POKO -> listOf(
            PetStageMeta(0, 0, "Trứng Thủy Tinh", "Hồ ngọc yên bình", "Chậm mà chắc — mục tiêu vững vàng bắt đầu từ bước đầu tiên 🛡️"),
            PetStageMeta(1, 25, "Poko Bé Bỏng", "Mai ngọc lấp lánh", "Xin chào! Chiếc mai nhỏ của mình đang cứng cáp dần lên rồi 💚"),
            PetStageMeta(2, 50, "Poko Vững Chãi", "Khăn biển pha lê", "Nửa chặng đường an tâm! Bạn đang làm rất tuyệt vời 💎"),
            PetStageMeta(3, 75, "Poko Bảo Hộ", "Cánh ngọc & Vầng sáng", "75% rồi! Mai ngọc tỏa sáng bảo vệ sự bình an của bạn ✨"),
            PetStageMeta(4, 100, "Poko Đại Hộ Vệ", "Vương miện Pha Lê", "HOÀN THÀNH 100%! Bạn thật kiên định và bản lĩnh 👑")
        )[safeStage]
    }
}

fun getTapLines(
    species: PetSpecies,
    isEnglish: Boolean = false
): List<String> {
    if (isEnglish) {
        return when (species) {
            PetSpecies.MOCHI -> listOf(
                "Meow meow~ Keep going, you've got this! 💚",
                "Every bit saved brings your goal closer ✨",
                "So cozy, give me another pat! 🐾",
                "You're doing amazing! 🌟"
            )
            PetSpecies.KITSUNE -> listOf(
                "Yip yip~ Steady little steps are more than enough! 🌸",
                "Fluffy tail, right? Thanks for visiting! ✨",
                "I'm always cheering right beside you! 💛"
            )
            PetSpecies.POKO -> listOf(
                "Slow and steady wins with zero stress 💚",
                "Financial peace of mind feels wonderful 💎",
                "My shell sparkles thanks to your consistency ✨"
            )
        }
    }
    return when (species) {
        PetSpecies.MOCHI -> listOf(
            "Meo meo~ Cố lên nhé! 💚",
            "Mỗi đồng tiết kiệm đều đáng quý ✨",
            "Êm quá, vuốt thêm đi nào! 🐾",
            "Bạn đang làm rất tốt đó! 🌟"
        )
        PetSpecies.KITSUNE -> listOf(
            "Yip yip~ Kiên trì từng chút một là đủ rồi! 🌸",
            "Đuôi mình mềm lắm đúng không? ✨",
            "Mình luôn đồng hành cùng bạn! 💛"
        )
        PetSpecies.POKO -> listOf(
            "Chậm mà chắc, không cần vội đâu 💚",
            "Bình an tài chính là tuyệt nhất 💎",
            "Mai mình sáng bóng nhờ bạn đó ✨"
        )
    }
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
