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
    val note: String,
    val fromWalletId: String? = null,
    val toWalletId: String? = null,
    val isPlanned: Boolean = true
)

private val HALF_MILLION_REGEX = Regex("""(?<![\p{L}\d])(\d+)\s*(?:tr|triệu|trieu)\s*(?:rưỡi|ruoi)""", RegexOption.IGNORE_CASE)
private val HALF_THOUSAND_REGEX = Regex("""(?<![\p{L}\d])(\d+)\s*(?:k|nghìn|nghin|ngàn|ngan)\s*(?:rưỡi|ruoi)""", RegexOption.IGNORE_CASE)
private val COMPOUND_MILLION_REGEX = Regex(
    """(?<![\p{L}\d])(\d+)\s*(?:tr|triệu|trieu)\s*(\d{1,3})(?!\d|[.,]\d|\s*(?:tr|triệu|trieu))(?:\s*(k|nghìn|nghin|ngàn|ngan))?""",
    RegexOption.IGNORE_CASE
)
private val COMPOUND_THOUSAND_REGEX = Regex(
    """(?<![\p{L}\d])(\d+)\s*(?:k|nghìn|nghin|ngàn|ngan)\s*(\d{1,3})(?!\d|[.,]\d|\s*(?:tr|triệu|trieu|k|nghìn|nghin|ngàn|ngan))(?:\s*(?:đồng|dong|đ|d))?""",
    RegexOption.IGNORE_CASE
)
private val THOUSANDS_SEPARATED_REGEX = Regex("""^\d{1,3}(?:[.,]\d{3})+$""")
private val BARE_SMALL_INT_REGEX = Regex("""^\d{1,3}$""")
private val AMOUNT_REGEX = Regex(
    """(?<![\p{L}\d])(\d{1,3}(?:[.,]\d{3})+|\d+(?:[.,]\d+)?)\s*(tr|triệu|trieu|k|nghìn|nghin|ngàn|ngan|vnđ|vnd|đồng|dong|đ|d)?(?![\p{L}\d])""",
    RegexOption.IGNORE_CASE
)

private fun normalizeVi(text: String): String {
    val decomposed = java.text.Normalizer.normalize(text.lowercase(Locale("vi", "VN")), java.text.Normalizer.Form.NFD)
    return decomposed
        .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
        .replace('đ', 'd')
}

private fun parseAmountFromLower(lower: String): Long? {
    val halfMillionMatch = HALF_MILLION_REGEX.find(lower)
    if (halfMillionMatch != null) {
        val base = halfMillionMatch.groupValues[1].toLongOrNull()
        return base?.let { it * 1_000_000L + 500_000L }?.takeIf { it > 0L }
    }
    val halfThousandMatch = HALF_THOUSAND_REGEX.find(lower)
    if (halfThousandMatch != null) {
        val base = halfThousandMatch.groupValues[1].toLongOrNull()
        return base?.let { it * 1_000L + 500L }?.takeIf { it > 0L }
    }
    val compoundMillion = COMPOUND_MILLION_REGEX.find(lower)
    if (compoundMillion != null) {
        val major = compoundMillion.groupValues[1].toLongOrNull()
        val subStr = compoundMillion.groupValues[2]
        val sub = subStr.toLongOrNull()
        val subUnit = compoundMillion.groupValues[3]
        if (major != null && sub != null) {
            val extra = if (subUnit.isNotEmpty()) {
                sub * 1_000L
            } else {
                when (subStr.length) {
                    1 -> sub * 100_000L
                    2 -> sub * 10_000L
                    else -> sub * 1_000L
                }
            }
            return (major * 1_000_000L + extra).takeIf { it > 0L }
        }
    }
    val compoundThousand = COMPOUND_THOUSAND_REGEX.find(lower)
    if (compoundThousand != null) {
        val major = compoundThousand.groupValues[1].toLongOrNull()
        val subStr = compoundThousand.groupValues[2]
        val sub = subStr.toLongOrNull()
        if (major != null && sub != null) {
            val extra = when (subStr.length) {
                1 -> sub * 100L
                2 -> sub * 10L
                else -> sub
            }
            return (major * 1_000L + extra).takeIf { it > 0L }
        }
    }
    val allMatches = AMOUNT_REGEX.findAll(lower).toList()
    if (allMatches.isEmpty()) return null
    val chosen = allMatches.firstOrNull { m ->
        m.groupValues[2].isNotEmpty() || THOUSANDS_SEPARATED_REGEX.matches(m.groupValues[1]) || m.groupValues[1].length >= 4
    } ?: allMatches.first()

    val rawNum = chosen.groupValues[1]
    val unit = chosen.groupValues[2].lowercase(Locale.ROOT)
    val multiplier = when (unit) {
        "tr", "triệu", "trieu" -> 1_000_000.0
        "k", "nghìn", "nghin", "ngàn", "ngan" -> 1_000.0
        else -> 1.0
    }
    val base = if (THOUSANDS_SEPARATED_REGEX.matches(rawNum)) {
        // e.g. "15.000", "15,000", "1.500.000" from Vietnamese Speech-to-Text
        rawNum.replace(".", "").replace(",", "").toDoubleOrNull()
    } else {
        rawNum.replace(',', '.').toDoubleOrNull()
    } ?: return null
    return (base * multiplier).roundToLong().takeIf { v -> v > 0L }
}

private fun extractFallbackDetail(trimmed: String): String {
    val allAnchors = SEGMENT_AMOUNT_ANCHOR_REGEX.findAll(trimmed).toList()
    val hasStrongAnchor = allAnchors.any { !BARE_SMALL_INT_REGEX.matches(it.value.trim()) }
    var withoutAmount = trimmed
    for (anchor in allAnchors.asReversed()) {
        if (hasStrongAnchor && BARE_SMALL_INT_REGEX.matches(anchor.value.trim())) continue
        withoutAmount = withoutAmount.removeRange(anchor.range)
    }
    val cleaned = withoutAmount
        .replace(
            Regex(
                """(?<![\p{L}\d])(hết|het|mất|mat|giá|gia|khoảng|khoang|tầm|tam|ngoài dự kiến|ngoai du kien|ngoài dự tính|ngoai du tinh|phát sinh|phat sinh|đột xuất|dot xuat|đã dự tính|da du tinh|trong dự tính|trong du tinh|unexpected|unplanned|planned)(?![\p{L}\d])""",
                RegexOption.IGNORE_CASE
            ),
            " "
        )
        .replace(Regex("""\s+"""), " ")
        .trim(' ', ',', ';', '.', '-', '•')
    if (cleaned.isBlank()) return ""
    return cleaned.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(Locale("vi", "VN")) else ch.toString()
    }
}

private fun detectTransferSubWallet(
    normalizedInput: String,
    wallets: List<com.goalpet.finance.data.local.WalletEntity>
): Pair<String, String>? {
    // 1. Try matching user's active non-main wallets by exact/normalized name (longest name first)
    val subWallets = wallets
        .filter { !it.isArchived && it.id != AppDatabase.MAIN_WALLET_ID }
        .sortedByDescending { it.name.length }

    for (w in subWallets) {
        val normName = normalizeVi(w.name).trim()
        if (normName.length >= 2 && normalizedInput.contains(normName)) {
            return w.id to w.name
        }
        // Also match without leading "vi " / "quy " / "muc tieu " prefix
        val stripped = normName
            .removePrefix("vi ")
            .removePrefix("quy ")
            .removePrefix("muc tieu ")
            .trim()
        if (stripped.length >= 3 && normalizedInput.contains(stripped)) {
            return w.id to w.name
        }
    }

    // 2. Fallback to built-in wallet aliases
    return when {
        normalizedInput.contains("tieu dung") || normalizedInput.contains("chi tieu") || normalizedInput.contains("spending") ->
            AppDatabase.SPENDING_WALLET_ID to "Ví Tiêu dùng"
        normalizedInput.contains("tiet kiem") || normalizedInput.contains("savings") || normalizedInput.contains("saving") ->
            AppDatabase.SAVINGS_WALLET_ID to "Ví Tiết kiệm"
        normalizedInput.contains("dau tu") || normalizedInput.contains("investment") || normalizedInput.contains("invest") ->
            AppDatabase.INVESTMENT_WALLET_ID to "Ví Đầu tư"
        else -> null
    }
}

fun parseQuickTransaction(
    rawInput: String,
    wallets: List<com.goalpet.finance.data.local.WalletEntity> = emptyList(),
    categories: List<com.goalpet.finance.data.local.CategoryEntity> = emptyList()
): ParsedQuickTransaction? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null
    val lower = trimmed.lowercase(Locale("vi", "VN"))
    val normalized = normalizeVi(trimmed)

    val amount: Long? = parseAmountFromLower(lower)

    val isFalseTransfer = normalized.contains("di chuyen") || normalized.contains("chuyen phat")
    val isTransfer = !isFalseTransfer && (
        listOf(
            "chuyen tien", "chuyen khoan", "chuyen sang", "chuyen qua", "chuyen vao", "chuyen ve",
            "chuyen tu", "nap vao", "nap tien", "rut tu", "rut ve", "rut tien",
            "bo vao vi", "bo vao quy", "dua sang", "transfer", "move from", "move to", "withdraw"
        ).any { normalized.contains(it) } ||
            normalized.startsWith("chuyen ") ||
            normalized.startsWith("rut ") ||
            normalized.startsWith("nap ")
    )

    if (isTransfer) {
        val toMain = listOf(
            "ve vi chinh", "sang vi chinh", "qua vi chinh", "vao vi chinh",
            "ve main", "sang main", "qua main", "vao main", "to main",
            "rut tu", "rut ve", "withdraw"
        ).any { normalized.contains(it) }

        val matchedSub = detectTransferSubWallet(normalized, wallets)
        val subId = matchedSub?.first
        val subName = matchedSub?.second ?: "Ví nhỏ"
        val fromId = if (toMain) subId else AppDatabase.MAIN_WALLET_ID
        val toId = if (toMain) AppDatabase.MAIN_WALLET_ID else subId
        val detail = if (toMain) "$subName → Ví chính" else "Ví chính → $subName"

        return ParsedQuickTransaction(
            type = TransactionType.TRANSFER,
            amount = amount,
            walletId = AppDatabase.MAIN_WALLET_ID,
            categoryGroup = "Chuyển ví",
            categoryDetail = detail,
            isUncertain = amount == null || subId == null,
            note = trimmed,
            fromWalletId = fromId,
            toWalletId = toId
        )
    }

    val isIncome = listOf(
        "lương", "luong", "thưởng", "thuong", "thu nhập", "thu nhap", "freelance",
        "salary", "bonus", "income", "paycheck"
    ).any { lower.contains(it) }

    if (isIncome) {
        val detail = when {
            lower.contains("lương") || lower.contains("luong") || lower.contains("salary") || lower.contains("paycheck") -> "Lương"
            lower.contains("thưởng") || lower.contains("thuong") || lower.contains("bonus") -> "Thưởng"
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

    val isUnexpected = listOf(
        "ngoai du kien", "ngoai du tinh", "khong du tinh", "phat sinh",
        "dot xuat", "bat ngo", "unexpected", "unplanned"
    ).any { normalized.contains(it) }

    val customMatchedCategory: Pair<String, String>? = categories
        .filter { !it.isIncome && !it.isHidden && it.detailName.trim().length >= 2 }
        .sortedByDescending { it.detailName.length }
        .firstOrNull { cat ->
            val normDetail = normalizeVi(cat.detailName).trim()
            normDetail.length >= 2 && normalized.contains(normDetail)
        }
        ?.let { it.groupName.ifBlank { "Khác" } to it.detailName }

    val matchedCategory: Pair<String, String>? = customMatchedCategory ?: when {
        lower.contains("ăn sáng") || lower.contains("an sang") || lower.contains("breakfast") -> "Ăn uống" to "Ăn sáng"
        lower.contains("ăn trưa") || lower.contains("an trua") || lower.contains("lunch") -> "Ăn uống" to "Ăn trưa"
        lower.contains("ăn tối") || lower.contains("an toi") || lower.contains("dinner") -> "Ăn uống" to "Ăn tối"
        lower.contains("cà phê") || lower.contains("cafe") || lower.contains("ca phe") || lower.contains("coffee") -> "Ăn uống" to "Cà phê"
        lower.contains("trà sữa") || lower.contains("tra sua") || lower.contains("milk tea") -> "Ăn uống" to "Trà sữa"
        lower.contains("xăng") || lower.contains("xang") || lower.contains("gas") || lower.contains("fuel") -> "Di chuyển" to "Xăng"
        lower.contains("taxi") || lower.contains("grab") || lower.contains("uber") -> "Di chuyển" to "Taxi"
        lower.contains("gửi xe") || lower.contains("gui xe") || lower.contains("parking") -> "Di chuyển" to "Gửi xe"
        lower.contains("thuê nhà") || lower.contains("thue nha") || lower.contains("rent") -> "Nhà ở" to "Tiền thuê nhà"
        lower.contains("điện") || lower.contains("dien") || lower.contains("electric") -> "Nhà ở" to "Điện"
        lower.contains("nước") || lower.contains("nuoc") || lower.contains("water") -> "Nhà ở" to "Nước"
        lower.contains("internet") || lower.contains("wifi") -> "Nhà ở" to "Internet"
        lower.contains("quần áo") || lower.contains("quan ao") || lower.contains("giày") || lower.contains("giay") -> "Mua sắm" to "Quần áo"
        lower.contains("mỹ phẩm") || lower.contains("my pham") -> "Mua sắm" to "Mỹ phẩm"
        lower.contains("gia dụng") || lower.contains("gia dung") || lower.contains("siêu thị") || lower.contains("sieu thi") -> "Mua sắm" to "Đồ gia dụng"
        lower.contains("thuốc") || lower.contains("thuoc") || lower.contains("medicine") -> "Sức khỏe" to "Thuốc"
        lower.contains("khám") || lower.contains("kham") || lower.contains("doctor") -> "Sức khỏe" to "Khám bệnh"
        lower.contains("sách") || lower.contains("sach") || lower.contains("book") -> "Giáo dục" to "Sách"
        lower.contains("phim") || lower.contains("movie") -> "Giải trí" to "Xem phim"
        else -> null
    }

    val resolvedGroup = matchedCategory?.first ?: "Khác"
    val resolvedDetail = matchedCategory?.second ?: extractFallbackDetail(trimmed)

    return ParsedQuickTransaction(
        type = TransactionType.EXPENSE,
        amount = amount,
        walletId = AppDatabase.SPENDING_WALLET_ID,
        categoryGroup = resolvedGroup,
        categoryDetail = resolvedDetail,
        isUncertain = amount == null || matchedCategory == null,
        note = trimmed,
        isPlanned = !isUnexpected
    )
}

private val SEGMENT_AMOUNT_ANCHOR_REGEX = Regex(
    """(?<![\p{L}\d])(?:\d+\s*(?:tr|triệu|trieu)\s*(?:rưỡi|ruoi)|\d+\s*(?:k|nghìn|nghin|ngàn|ngan)\s*(?:rưỡi|ruoi)|\d+\s*(?:tr|triệu|trieu)\s*\d{1,3}(?!\d|[.,]\d|\s*(?:tr|triệu|trieu))(?:\s*(?:k|nghìn|nghin|ngàn|ngan))?|\d+\s*(?:k|nghìn|nghin|ngàn|ngan)\s*\d{1,3}(?!\d|[.,]\d|\s*(?:tr|triệu|trieu|k|nghìn|nghin|ngàn|ngan))(?:\s*(?:đồng|dong|đ|d))?|(?:\d{1,3}(?:[.,]\d{3})+|\d+(?:[.,]\d+)?)\s*(?:tr|triệu|trieu|k|nghìn|nghin|ngàn|ngan|vnđ|vnd|đồng|dong|đ|d)?)(?![\p{L}\d])""",
    RegexOption.IGNORE_CASE
)

private val LEADING_CONNECTOR_REGEX = Regex(
    """^[\s,;.\-•]+|(?:^(?:và|va|rồi|roi|thêm|them|với|voi|sau đó|sau do|and|then|plus)\s+)+""",
    RegexOption.IGNORE_CASE
)

/**
 * Splits a multi-item spoken or typed utterance into individual transactions using
 * amount anchors (works even when Vietnamese speech-to-text omits commas, e.g.
 * "ăn sáng 35 nghìn cà phê 45 nghìn đổ xăng 80 nghìn").
 */
fun parseQuickTransactionList(
    rawInput: String,
    wallets: List<com.goalpet.finance.data.local.WalletEntity> = emptyList(),
    categories: List<com.goalpet.finance.data.local.CategoryEntity> = emptyList()
): List<ParsedQuickTransaction> {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return emptyList()

    val explicitChunks = trimmed
        .split(Regex("""[\n;]+"""))
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    val results = mutableListOf<ParsedQuickTransaction>()
    for (chunk in explicitChunks) {
        val rawMatches = SEGMENT_AMOUNT_ANCHOR_REGEX.findAll(chunk).toList()
        val strongMatches = rawMatches.filter { !BARE_SMALL_INT_REGEX.matches(it.value.trim()) }
        val matches = if (strongMatches.isNotEmpty()) strongMatches else rawMatches
        if (matches.size <= 1) {
            parseQuickTransaction(chunk, wallets, categories)?.let { results.add(it) }
            continue
        }
        var cursor = 0
        for (m in matches) {
            val end = m.range.last + 1
            val rawSegment = chunk.substring(cursor, end).trim()
            val cleaned = rawSegment.replace(LEADING_CONNECTOR_REGEX, "").trim()
            if (cleaned.isNotEmpty()) {
                parseQuickTransaction(cleaned, wallets, categories)?.let { results.add(it) }
            }
            cursor = end
        }
    }
    return results
}
