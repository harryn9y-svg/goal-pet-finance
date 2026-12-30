# TECHNICAL DESIGN DOCUMENT — GoalPet Finance

**Nền tảng:** Android (Native Kotlin)  
**Kiến trúc:** Clean-lite MVVM + Unidirectional Data Flow (UDF)  
**Định hướng lưu trữ:** 100% Local-first (Room SQLite + SharedPreferences + SAF JSON Backup)

---

## 1. Tech Stack & Phiên bản mục tiêu

| Thành phần | Công nghệ / Thư viện | Phiên bản | Vai trò |
| :--- | :--- | :--- | :--- |
| **Ngôn ngữ** | Kotlin (JVM 17) | `2.0.21` | Ngôn ngữ lập trình chính, Coroutines & Flow |
| **Build System** | Android Gradle Plugin + Version Catalog | `8.6.1` | Quản lý build & dependencies (`libs.versions.toml`) |
| **SDK** | `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35` | Android 8.0 → 15 | Hỗ trợ `java.time.*` native, tương thích rộng |
| **UI Toolkit** | Jetpack Compose + Material 3 | BOM `2024.12.01` | Giao diện khai báo, Design System light/dark |
| **Navigation** | Navigation Compose | `2.8.5` | 4-tab Bottom Nav + Detail/Settings routes |
| **Database** | Room Runtime + Room KTX + KSP | `2.6.1` / KSP `2.0.21-1.0.27` | SQLite cục bộ (Schema v2), reactive `Flow`, atomic `withTransaction` |
| **Security** | AndroidX Biometric + Java `MessageDigest` / `SecureRandom` | `1.1.0` | `BiometricPrompt`, Salted SHA-256 cho PIN & Recovery Code |
| **Graphics & Charts** | Compose `Canvas` (`DrawScope`, `Path`, `Animatable`) | Native Compose | Render Virtual Pet 3 loài × 5 giai đoạn & Donut/Bar Charts không phụ thuộc thư viện nặng |
| **Backup / Restore** | Android Storage Access Framework (SAF) + `org.json` | Native Android | Xuất/nhập file `.json` an toàn, không cần quyền `READ/WRITE_EXTERNAL_STORAGE` |

---

## 2. Kiến trúc Android Clean-lite

Để giữ codebase gọn nhẹ, dễ bảo trì nhưng vẫn tách bạch hoàn toàn nghiệp vụ tài chính khỏi giao diện, ứng dụng áp dụng kiến trúc **Clean-lite 3 lớp** trong package `com.goalpet.finance`:

```text
com.goalpet.finance
├── data/
│   ├── local/
│   │   ├── Entities.kt          # Room @Entity (7 bảng v2), Enum, GoalWithBalance projection
│   │   ├── Daos.kt              # Room @Dao trả về Flow<T> & suspend queries
│   │   └── AppDatabase.kt       # RoomDatabase singleton v2, TypeConverters, MIGRATION_1_2
│   ├── AppPreferences.kt        # SharedPreferences (ngôn ngữ, tiền tệ, PIN/Recovery hash, biometric, onboarding)
│   ├── LocalBackupManager.kt    # SAF JSON Export/Import + schema validation + atomic restore
│   └── FinanceRepository.kt     # Cổng duy nhất thay đổi sổ cái (db.withTransaction), thực thi Business Rules
├── domain/
│   ├── FinanceCalculators.kt    # Pure Kotlin: AppCurrency, formatMoney, calculateSavingsPlan, petStageForPercent, parseQuickTransaction
│   ├── InsightsCalculators.kt   # Pure Kotlin: calculateCategorySlices, calculateThreeMonthComparison
│   └── Phase2AwarenessEngine.kt # Pure Kotlin: Proactive awareness, budget thresholds & recurring due evaluation
└── ui/
    ├── FinanceViewModel.kt      # AndroidViewModel: expose StateFlow / SharedFlow, gọi Repository
    ├── GoalPetApp.kt            # Root composable: Lock Gate, Onboarding Gate, CompositionLocalProvider, NavHost
    ├── theme/                   # Color.kt, Theme.kt, Type.kt (Sage Emerald + Warm Amber + tnum)
    ├── i18n/                    # AppStrings.kt (Song ngữ VI / EN qua CompositionLocal)
    ├── components/              # VirtualPetCanvas.kt, ExpensePieChart.kt, reusable cards/sheets
    └── screens/                 # GoalsScreens, WalletsTransactionsInsightsScreens, WalletDetailScreen,
                                 # CategoryManagementScreen, RecurringAndBudgetScreens, OnboardingScreen, SettingsAndLockScreens
```

### Quy tắc phụ thuộc giữa các lớp
- `domain/` là **Pure Kotlin**, không phụ thuộc Android Context hay Compose UI → kiểm thử JVM unit test chạy tức thời (`< 1s`).
- `data/FinanceRepository` là **nơi duy nhất** thực thi ghi sổ cái (`recordIncome`, `recordExpense`, `recordTransfer`, `editTransaction`, `deleteTransaction`, `createGoal`, `archiveWallet`). Mọi hàm ghi trả về `sealed class LedgerResult` (`Success(message)` hoặc `Error(reason)`) để UI hiển thị phản hồi rõ ràng mà không nuốt lỗi.
- `ui/` chỉ đọc `StateFlow` từ `FinanceViewModel` và gửi hành động (intent) ngược lên ViewModel; không gọi DAO trực tiếp.

---

## 3. Quản lý trạng thái (State Management)

### 3.1. Reactive `StateFlow` & `SharedFlow`
- **Dữ liệu bền vững từ Room:** DAO trả về `Flow<List<...>>`, được chuyển đổi tại `FinanceViewModel` bằng `.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue)` để tự động ngắt thu thập sau 5 giây khi app vào nền, tiết kiệm pin nhưng vẫn giữ state khi xoay màn hình.
- **Trạng thái dẫn xuất (Derived State):**
  - `totalAssets: StateFlow<Long>` = `wallets.map { it.sumOf { w -> w.balance } }` (đảm bảo không cộng trùng Goal Wallet).
  - `totalGoalAllocated: StateFlow<Long>` = `goals.map { it.sumOf { g -> g.currentBalance } }`.
- **Sự kiện một lần (One-shot Events):** `_events = MutableSharedFlow<String>(extraBufferCapacity = 4)` dùng cho Snackbar thông báo kết quả giao dịch, milestone Pet mới mở khóa hoặc lỗi nghiệp vụ.
- **Trạng thái cấu hình cục bộ:** `language`, `currency`, `isPinEnabled`, `isBiometricEnabled`, `isUnlocked` giữ trong `MutableStateFlow` đồng bộ với `AppPreferences`.

### 3.2. `CompositionLocal` cho i18n & Định dạng tiền tệ
Tại `GoalPetApp` (gốc cây Compose), ứng dụng cung cấp:
- `LocalAppStrings`: chứa bộ chuỗi ngôn ngữ hiện hành (`AppLanguage.VI` hoặc `AppLanguage.EN`).
- `LocalCurrency`: chứa `AppCurrency` hiện hành (`VND`, `USD`, `EUR`, `JPY`).

Nhờ `CompositionLocal`, khi người dùng đổi ngôn ngữ hoặc đơn vị tiền tệ trong `Settings`, toàn bộ cây giao diện tự động recompose tức thì mà không cần truyền tham số lồng sâu qua hàng chục composable.

---

## 4. Toán học tài chính số nguyên & Đa tiền tệ

- **Lưu trữ `Long` (64-bit signed integer):** Toàn bộ `balance`, `amount`, `targetAmount`, `monthlyLimit` dùng `Long` (giới hạn lên đến `9 × 10^18`, dư sức cho VND hàng nghìn tỷ).
- **Tránh lỗi dấu phẩy động:** Không bao giờ dùng `Float`/`Double` để lưu hoặc cộng/trừ số dư. `Double` chỉ xuất hiện tạm thời ở bước tính tỷ lệ hiển thị (`displayProgressPercent`, `ExpenseCategorySlice.percentage`, `deltaPercent`) và bước `ceil(...)` của `calculateSavingsPlan`.
- **Định dạng hiển thị (`formatMoney`):**
  - `VND`: dùng `Locale("vi", "VN")`, hậu tố `đ` (VD: `12.500.000đ`).
  - `USD` / `EUR` / `JPY`: dùng `Locale.US`, tiền tố `$` / `€` / `¥` (VD: `$1,250`, `€900`, `¥50,000`).
  - Chữ số tài chính dùng `fontFeatureSettings = "tnum"` (`tabular-nums`) để các cột số thẳng hàng.
- **Nguyên tắc đổi tiền tệ hiển thị:** Thay đổi `AppCurrency` thay đổi ký hiệu và quy tắc phân tách hiển thị (không tự động quy đổi tỷ giá online vì app là 100% Local-first, offline).

---

## 5. Đồ họa & Biểu đồ thuần Compose Canvas

### 5.1. `VirtualPetCanvas` (`VirtualPetAvatar`)
- Vẽ hoàn toàn bằng vector trên Jetpack Compose `Canvas` (`DrawScope`, `Path`, `Brush`, `withTransform`), không cần tải ảnh bitmap nặng hay Lottie JSON ngoài.
- **3 loài Pet độc lập:** `MOCHI` (Mèo Mây — tông Sage/Cream), `KITSUNE` (Cáo Sakura — tông Coral/Pink), `POKO` (Rùa Ngọc — tông Mint/Teal).
- **5 giai đoạn tiến hóa (`0..4`):** Render phụ kiện lũy tiến theo `highestStageUnlocked` (Trứng → Sơ sinh + mầm/hoa → Khăn choàng → Cánh + hào quang → Vương miện kỷ niệm). Hỗ trợ chế độ `isSilhouette = true` cho các giai đoạn chưa mở khóa.
- **Hoạt ảnh (Animation):** `rememberInfiniteTransition` cho chuyển động nhấp nhô nhẹ (idle breathing/floating) và `Animatable` với `spring` physics khi người dùng chạm tương tác (`interactive = true`), kèm bong bóng lời động viên thân thiện.

### 5.2. `ExpensePieChart` & So sánh 3 tháng
- **Donut / Pie Chart (`ExpensePieChart.kt`):** Vẽ cung `drawArc` theo `List<ExpenseCategorySlice>`, chọn lát để xem chi tiết số tiền & tỷ trọng %, hỗ trợ lọc theo tháng hiện tại hoặc toàn thời gian.
- **Biểu đồ cột 4 tháng (`ThreeMonthComparison`):** Hiển thị `Month -3`, `Month -2`, `Month -1` và `Current Month`, làm nổi bật tháng hiện tại, hiển thị đường/nhãn trung bình 3 tháng trước và danh mục biến động lớn nhất (`topChangingCategory`).

---

## 6. Sao lưu & Khôi phục cục bộ (Local JSON Backup / Restore qua SAF)

### 6.1. Cơ chế Storage Access Framework (SAF)
- Sử dụng `ActivityResultContracts.CreateDocument("application/json")` để xuất file sao lưu (tên mặc định `goalpet_backup_YYYYMMDD_HHmm.json`) và `ActivityResultContracts.OpenDocument()` để chọn file khôi phục.
- **Ưu điểm:** Không yêu cầu quyền bộ nhớ nhạy cảm trên Android 10–15, người dùng toàn quyền chọn lưu file vào Bộ nhớ máy, Thẻ nhớ hoặc Google Drive cá nhân của họ.

### 6.2. Cấu trúc JSON Backup
```json
{
  "app": "GoalPetFinance",
  "schemaVersion": 2,
  "exportedAt": 1767060000000,
  "currency": "VND",
  "data": {
    "wallets": [ ... ],
    "goals": [ ... ],
    "transactions": [ ... ],
    "categories": [ ... ],
    "petMilestones": [ ... ],
    "recurringTransactions": [ ... ],
    "budgets": [ ... ]
  }
}
```

### 6.3. Quy trình Restore an toàn (Atomic All-or-Nothing)
1. **Parse & Validate trước khi ghi:** Kiểm tra JSON hợp lệ, `app == "GoalPetFinance"`, `schemaVersion <= CURRENT_SCHEMA_VERSION`, tồn tại `wallet_main` & `wallet_spending`, không có ví nào `balance < 0`, không vi phạm khóa ngoại `goals.walletId → wallets.id` và `pet_milestones.goalId → goals.id`.
2. **Ghi nguyên tử trong `db.withTransaction`:** Xóa dữ liệu cũ theo thứ tự ngược khóa ngoại (`pet_milestones` → `goals` → `recurring_transactions` → `transactions` → `budgets` → `categories` → `wallets`), sau đó chèn dữ liệu mới theo thứ tự thuận khóa ngoại (`wallets` → `categories` → `goals` → `pet_milestones` → `transactions` → `recurring_transactions` → `budgets`).
3. Nếu bất kỳ bước nào ném ngoại lệ, Room tự động rollback — dữ liệu cũ trên máy hoàn toàn không bị ảnh hưởng.

---

## 7. Mô hình Bảo mật cục bộ (Local Security Model)

1. **Lưu trữ mật khẩu băm (Salted SHA-256):**
   - Mỗi lần tạo hoặc đổi PIN, sinh `salt` 16 byte từ `java.security.SecureRandom`.
   - Tính `hash = SHA-256("$salt:$pin")` và lưu vào `SharedPreferences` (`MODE_PRIVATE`).
   - Áp dụng cơ chế tương tự cho **Recovery Code** (`recovery_salt` + `recovery_hash`).
2. **Khóa màn hình (Lock Gate):**
   - Khi `isPinEnabled == true` và `!isUnlocked`, `GoalPetApp` render `PinLockScreen` ở tầng cao nhất, che hoàn toàn nội dung tài chính bên dưới.
   - Hỗ trợ `BiometricPrompt` (AndroidX Biometric `1.1.0`, `BIOMETRIC_STRONG or BIOMETRIC_WEAK`) với fallback nút *"Dùng mã PIN"*.
3. **Chính sách quyền riêng tư & Backup hệ điều hành:**
   - Không yêu cầu quyền `INTERNET` cho các tác vụ cốt lõi, không tích hợp SDK quảng cáo hay tracking bên thứ ba.
   - Cấu hình `backup_rules.xml` và `data_extraction_rules.xml` để loại trừ `goalpet_prefs.xml` (chứa PIN/Recovery hash) khỏi Android Auto Backup.

---

## 8. Chiến lược Kiểm thử (Testing Strategy)

| Tầng kiểm thử | Công cụ | Phạm vi ưu tiên |
| :--- | :--- | :--- |
| **Unit Tests (JVM)** | JUnit 4 (`app/src/test/`) | - `FinanceDomainTest`: `calculateSavingsPlan`, `GoalWithBalance` (100% cap & over-target), `petStageForPercent`, `parseQuickTransaction` (ăn sáng 10k, lương 18tr, input mơ hồ), `formatMoney` đa tiền tệ, `AppPreferences.hashPin` deterministic & salt isolation.<br>- `InsightsCalculatorsTest`: `calculateCategorySlices`, `calculateCategorySlicesForMonth`, `calculateThreeMonthComparison` (chuyển giao năm, không có baseline 3 tháng trước, top changing category).<br>- Backup JSON serialization/validation & Recovery Code verification. |
| **Database & Repository Tests** | Room In-Memory DB / AndroidJUnit4 | - Hub-and-Spoke transfer enforcement (chặn ví nhánh → ví nhánh).<br>- Negative-Balance Guard khi `recordExpense`, `recordTransfer`, `editTransaction`, `deleteTransaction`.<br>- Atomic `createGoal` (Goal + GoalWallet 1-1 + `CREATED` milestone).<br>- Non-punitive withdrawal & Post-completion withdrawal (`POST_COMPLETE_WITHDRAW`).<br>- Room Migration `1 → 2` bảo toàn dữ liệu cũ. |
| **Build & Static Checks** | Gradle `./gradlew testDebugUnitTest assembleDebug` | Đảm bảo compile sạch Kotlin 2.0 + KSP Room, toàn bộ unit test pass 100%, không có cảnh báo lỗi schema. |
| **Manual QA / UX Checklist** | Emulator / Android device (360dp width) | Kiểm tra Dark/Light mode, chuyển đổi VI/EN tức thì, kích thước touch target ≥ 48dp, không bị che khuất trên màn hình nhỏ, animation Pet mượt mà. |
