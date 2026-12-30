# BUSINESS RULES & EDGE CASES — GoalPet Finance

**Phiên bản:** 1.0 (Đồng bộ với kiến trúc Kotlin / Compose / Room v2)  
**Định vị sản phẩm:** Goal-first, Local-first Personal Finance App  
**Thông điệp cốt lõi:** *"Save for what matters – Tiết kiệm cho điều bạn thực sự mong muốn."*

Tài liệu này định nghĩa toàn bộ quy tắc nghiệp vụ bất biến (business invariants) và cách xử lý các trường hợp biên (edge cases) của hệ thống. Mọi thao tác thay đổi số dư đều phải thực thi nguyên tử (`db.withTransaction`) tại tầng Repository.

---

## 1. Nguyên tắc nền tảng (Core Product Principles)

1. **Local-first & User-reported:** Toàn bộ dữ liệu tài chính được lưu cục bộ trên thiết bị Android (SQLite qua Room) do người dùng tự ghi nhận. Ứng dụng không kết nối tài khoản ngân hàng, không đồng bộ số dư tự động và luôn minh bạch nhãn *"Dữ liệu tự ghi nhận trên thiết bị"*.
2. **Mô hình Ví Hub-and-Spoke (Ví trung tâm – Ví nhánh):** `Ví chính (Main Wallet)` đóng vai trò điểm trung chuyển duy nhất giữa thu nhập và tất cả các ví nhánh (`Spending`, `Savings`, `Investment`, `Custom`, `Goal Wallet`).
3. **Single Source of Truth (Một nguồn sự thật duy nhất):** Số dư của mỗi `Savings Goal` **luôn được đọc trực tiếp** từ `Goal Wallet` liên kết 1-1. Không lưu trữ bản sao số dư riêng trên bảng `goals`.
4. **Non-punitive Design (Không trừng phạt – Không phán xét):** Rút tiền khỏi mục tiêu hoặc phát sinh chi tiêu ngoài dự kiến (`Unexpected`) là điều bình thường trong đời sống. Virtual Pet không bao giờ chết, không bị ốm, không tụt cấp và không bị mất các mốc thành tựu đã mở khóa.
5. **Toán học số nguyên (Integer Arithmetic):** Mọi giá trị tiền tệ được lưu dưới dạng số nguyên `Long` (`>= 0`) để loại bỏ hoàn toàn sai số làm tròn dấu phẩy động.

---

## 2. Quy tắc Ví (Wallet Rules)

### 2.1. Phân loại ví (`WalletType`)
| Loại ví | ID mặc định / Quy ước | Vai trò | Có thể Archive? |
| :--- | :--- | :--- | :--- |
| `MAIN` | `wallet_main` | Ví trung tâm (Hub). Nhận mọi khoản `INCOME` và làm cầu nối cho mọi `TRANSFER`. | **Không** (Cốt lõi) |
| `SPENDING` | `wallet_spending` | Ví chi tiêu hàng ngày mặc định cho `EXPENSE`. | **Không** (Cốt lõi) |
| `SAVINGS` | `wallet_savings` | Ví tiết kiệm chung (không gắn mục tiêu cụ thể). | Có (khi `balance == 0`) |
| `INVESTMENT` | `wallet_investment` | Ví phân bổ đầu tư. | Có (khi `balance == 0`) |
| `CUSTOM` | `w_<uuid>` | Ví tùy chỉnh do người dùng tạo thêm (VD: Quỹ khẩn cấp, Du lịch ngắn hạn). | Có (khi `balance == 0`) |
| `GOAL` | `gw_<uuid>` | Ví mục tiêu tạo tự động 1-1 khi tạo `Savings Goal`. | Theo vòng đời Goal (khi `balance == 0`) |

### 2.2. Quy tắc số dư & vòng đời ví
- **BR-W01 (Không âm số dư):** Với mọi ví `w`, luôn đảm bảo `w.balance >= 0`. Mọi giao dịch làm `w.balance < 0` phải bị từ chối trước khi ghi xuống database.
- **BR-W02 (Khởi tạo mặc định):** Khi khởi chạy lần đầu, hệ thống tự động tạo 4 ví mặc định (`MAIN`, `SPENDING`, `SAVINGS`, `INVESTMENT`) với số dư `0đ` (người dùng có thể thiết lập số dư ban đầu trong Onboarding thông qua giao dịch `INCOME` / `TRANSFER` tương ứng).
- **BR-W03 (Lưu trữ thay vì xóa cứng):** Không xóa cứng ví đã có lịch sử giao dịch. Khi người dùng lưu trữ (`isArchived = true`):
  - Cấm lưu trữ `MAIN` và `SPENDING`.
  - Bắt buộc `balance == 0` (nếu còn số dư, yêu cầu chuyển toàn bộ về `MAIN` trước).
  - Toàn bộ giao dịch lịch sử liên quan đến ví vẫn được giữ nguyên để đối soát và tính thống kê.
  - Ví đã lưu trữ không thể tham gia vào giao dịch `EXPENSE` hoặc `TRANSFER` mới.

---

## 3. Quy tắc Giao dịch (Transaction Rules)

Hệ thống hỗ trợ 3 loại giao dịch (`TransactionType`): `INCOME`, `EXPENSE`, `TRANSFER`. Mọi giao dịch bắt buộc `amount > 0`.

### 3.1. Thu nhập (`INCOME`)
- **BR-T01:** Mọi khoản `INCOME` **luôn được cộng trực tiếp vào `MAIN` Wallet** (`walletId = wallet_main`).
- **BR-T02:** Sử dụng danh mục thu nhập (`isIncome = true`, VD: Lương, Thưởng, Freelance, Thu nhập khác).
- **BR-T03:** `MainWallet.balance += amount`. Làm tăng `Total Recorded Assets` đúng bằng `amount`.

### 3.2. Chi tiêu (`EXPENSE`)
- **BR-T04:** Mặc định trừ từ `SPENDING` Wallet (`wallet_spending`), người dùng có thể chọn ví hợp lệ khác (`MAIN`, `SAVINGS`, `INVESTMENT`, `CUSTOM`) chưa bị archive.
- **BR-T05 (Cấm chi trực tiếp từ Goal Wallet):** Không được phép ghi nhận `EXPENSE` trực tiếp từ ví có `type == GOAL`. Nếu muốn dùng tiền trong Goal để chi tiêu, người dùng phải `TRANSFER` từ `Goal Wallet → Main Wallet` trước (sau đó chi từ `Main` hoặc chuyển sang `Spending`).
- **BR-T06 (Kiểm tra đủ số dư):** Bắt buộc `amount <= wallet.balance`.
- **BR-T07 (Danh mục 2 cấp & Thuộc tính Planned/Unexpected):**
  - Chi tiêu gắn danh mục 2 cấp: `categoryGroup → categoryDetail` (VD: `Ăn uống → Ăn sáng`).
  - Thuộc tính `isPlanned: Boolean` độc lập với danh mục: `true` = Đã dự tính (`Planned`), `false` = Ngoài dự kiến (`Unexpected`).
- **BR-T08:** `Wallet.balance -= amount`. Làm giảm `Total Recorded Assets` đúng bằng `amount`.

### 3.3. Chuyển tiền nội bộ (`TRANSFER` — Hub-and-Spoke)
- **BR-T09 (Bắt buộc qua Main Wallet):** Trong mọi giao dịch `TRANSFER`, `fromWalletId != toWalletId` và **ít nhất một đầu phải là `wallet_main`** (`fromWalletId == MAIN || toWalletId == MAIN`).
- **BR-T10 (Cấm chuyển trực tiếp giữa 2 ví nhánh):** Không cho phép chuyển trực tiếp `Spending → Goal`, `Goal A → Goal B`, hay `Savings → Investment`. Người dùng thực hiện 2 bước rõ ràng qua `Main Wallet`.
- **BR-T11 (Kiểm tra ví hợp lệ & số dư):** Cả 2 ví phải tồn tại, không bị archive (`!isArchived`), và `amount <= fromWallet.balance`.
- **BR-T12 (Bảo toàn tổng tài sản):** `fromWallet.balance -= amount`, `toWallet.balance += amount`. `Total Recorded Assets` **không thay đổi**.

### 3.4. Sửa và Xóa giao dịch (Edit / Delete & Negative-Balance Guard)
- **BR-T13 (Xóa giao dịch nguyên tử với Negative-Balance Guard):** Khi xóa giao dịch `tx`, hệ thống tính số dư hoàn tác trước khi ghi:
  - Xóa `INCOME`: hoàn tác `wallet.balance - tx.amount`. Nếu `wallet.balance < tx.amount` → **Chặn xóa** (báo lỗi: sẽ làm ví bị âm số dư).
  - Xóa `EXPENSE`: hoàn tác `wallet.balance + tx.amount` (luôn hợp lệ vì làm tăng số dư).
  - Xóa `TRANSFER`: hoàn tác `toWallet.balance - tx.amount` và `fromWallet.balance + tx.amount`. Nếu `toWallet.balance < tx.amount` → **Chặn xóa**.
- **BR-T14 (Chỉnh sửa giao dịch nguyên tử với Negative-Balance Guard):** Khi chỉnh sửa `txOld → txNew` trong cùng một `db.withTransaction`:
  - Bước 1: Tính toán số dư giả lập sau khi đảo ngược `txOld` và áp dụng `txNew` trên tất cả các ví liên quan (hỗ trợ trường hợp thay đổi số tiền, thay đổi ví, ghi chú, danh mục, `isPlanned`, thời gian).
  - Bước 2: Kiểm tra ràng buộc toàn vẹn (`txNew` hợp lệ theo Hub-and-Spoke, không chi từ Goal Wallet, không dùng ví archived, và **mọi ví liên quan sau khi cập nhật đều có `balance >= 0`**).
  - Bước 3: Nếu bất kỳ ví nào `< 0` → Rollback toàn bộ transaction và báo lỗi rõ tên ví bị thiếu hụt.
  - Bước 4: Nếu `txNew` là `TRANSFER` liên quan đến `Goal Wallet`, chạy lại đánh giá mốc `PetMilestone` và trạng thái `COMPLETED` (không thu hồi mốc đã đạt nếu số dư giảm).
- **BR-T15 (Quick NLP Entry — Không tự đoán ngầm):** Nhập nhanh ngôn ngữ tự nhiên (VD: `"ăn sáng 35k"`, `"lương 15tr"`) luôn hiển thị **Preview Card** để người dùng xác nhận trước khi lưu. Nếu thiếu số tiền hoặc không nhận diện được danh mục (`isUncertain = true`), hệ thống yêu cầu người dùng bổ sung thủ công.

---

## 4. Quy tắc Mục tiêu tiết kiệm & Ví mục tiêu (Savings Goal & Goal Wallet)

- **BR-G01 (Liên kết 1-1 bất biến):** Khi tạo mới 1 `Savings Goal` (`name` không rỗng, `targetAmount > 0`), hệ thống tạo nguyên tử trong 1 transaction:
  1. Một `WalletEntity` với `type = GOAL`, `balance = 0`.
  2. Một `GoalEntity` liên kết `walletId` duy nhất (`UNIQUE INDEX`).
  3. Một `PetMilestoneEntity` khởi tạo với mã `CREATED`.
- **BR-G02 (Single Source of Truth):** Số dư hiện tại của Goal (`currentBalance`) luôn được truy vấn qua `INNER JOIN wallets ON goals.walletId = wallets.id` (`GoalWithBalance`). Không có trường `savedAmount` độc lập trong bảng `goals`.
- **BR-G03 (Vòng đời trạng thái `GoalStatus`):**
  - `ACTIVE`: Đang tích lũy bình thường.
  - `PAUSED`: Tạm dừng mục tiêu (không tính vào nhịp nhắc chủ động, vẫn cho phép tiếp tục `ACTIVE` bất cứ lúc nào).
  - `COMPLETED`: Đã từng đạt `currentBalance >= targetAmount` (`displayProgressPercent == 100`). Không thể chuyển `COMPLETED` sang `PAUSED`.
  - `ARCHIVED`: Đã lưu trữ vào kho kỷ niệm (chỉ archive Goal Wallet khi `balance == 0`).

---

## 5. Quy tắc Tiến độ mục tiêu & Kế hoạch tiết kiệm (Goal Progress & Savings Plan)

- **BR-P01 (Số tiền còn thiếu):**
  $$\text{remainingAmount} = \max(0,\; \text{targetAmount} - \text{currentBalance})$$
- **BR-P02 (Giới hạn hiển thị 100% & Bảo toàn số dư vượt mục tiêu):**
  - Phần trăm hiển thị trên thanh tiến độ luôn bị chặn trong `[0, 100]`:
    $$\text{displayProgressPercent} = \text{clamp}\!\left(\left\lfloor \frac{\text{currentBalance}}{\text{targetAmount}} \times 100 \right\rfloor,\; 0,\; 100\right)$$
  - Khi `currentBalance > targetAmount` (`isOverTarget == true`): thanh tiến độ vẫn hiển thị `100%` (kèm badge vượt mục tiêu), `remainingAmount = 0`, và **số dư thực tế (`currentBalance`) vẫn được giữ và hiển thị chính xác tuyệt đối** (VD: `22.500.000đ / 20.000.000đ`).
- **BR-P03 (Kế hoạch tiết kiệm — Savings Plan):**
  - Nếu `deadlineEpochDay == null`: không tính kế hoạch theo ngày/tuần/tháng (trả về `null`).
  - Nếu có `deadlineEpochDay`:
    - `daysRemaining = max(1, deadlineEpochDay - todayEpochDay)` (tránh chia cho 0 khi đến hạn hoặc quá hạn).
    - Nếu `remainingAmount == 0`: `perDay = perWeek = perMonth = 0`.
    - Ngược lại:
      - `perDay = ceil(remainingAmount / daysRemaining)`
      - `perWeek = ceil(remainingAmount / max(1.0, daysRemaining / 7.0))`
      - `perMonth = ceil(remainingAmount / max(1.0, daysRemaining / 30.0))`
  - Ví dụ chuẩn: Mục tiêu `25.000.000đ`, đã có `5.000.000đ`, còn `300` ngày (~10 tháng) → `remainingAmount = 20.000.000đ`, `perMonth = 2.000.000đ`.

---

## 6. Quy tắc Nạp / Rút tiền Mục tiêu & Hoàn thành (Deposit, Withdrawal & Completion)

- **BR-D01 (Nạp tiền vào Goal — Deposit):**
  - Thực chất là giao dịch `TRANSFER` từ `MAIN → GoalWallet`.
  - Khi nạp thành công, hệ thống tự động tính `pct = floor(newBalance / targetAmount * 100)`, cập nhật `highestStageUnlocked = max(highestStageUnlocked, petStageForPercent(pct))` và mở khóa tất cả các mốc (`PCT_25`, `PCT_50`, `PCT_75`, `COMPLETED`) mà Goal chưa từng có trong `pet_milestones`.
  - Nếu người dùng nạp một lần nhảy thẳng từ `0% → 80%`, hệ thống mở khóa đầy đủ cả 3 mốc `PCT_25`, `PCT_50`, `PCT_75` để lịch sử hành trình không bị thiếu.
- **BR-D02 (Hoàn thành mục tiêu — Completion):**
  - Khi `pct >= 100` và `goal.status != COMPLETED`: tự động chuyển `status = COMPLETED`, ghi `completedAt = now()`, mở khóa mốc `COMPLETED` và `highestStageUnlocked = 4`.
- **BR-D03 (Rút tiền khỏi Goal — Withdrawal):**
  - Thực chất là giao dịch `TRANSFER` từ `GoalWallet → MAIN`.
  - Không giới hạn số lần rút miễn là `0 < amount <= GoalWallet.balance`.
  - Số dư Goal và `displayProgressPercent` giảm theo số dư thực tế mới, `Savings Plan` được tính lại ngay lập tức.
  - **Không trừng phạt:** Không xóa bất kỳ bản ghi nào trong `pet_milestones`, không giảm `highestStageUnlocked`.
- **BR-D04 (Rút tiền sau khi hoàn thành — Post-Completion Withdrawal):**
  - Người dùng hoàn toàn có quyền rút tiền từ Goal đã `COMPLETED` về `MAIN` để mua sắm/thực hiện mục tiêu (VD: rút 20tr mua MacBook).
  - Hệ thống giữ nguyên trạng thái lịch sử đã hoàn thành (`status = COMPLETED`, `completedAt`, mốc `COMPLETED`, `highestStageUnlocked = 4`).
  - Ghi nhận thêm 1 sự kiện lịch sử `POST_COMPLETE_WITHDRAW` trong `pet_milestones` kèm số tiền rút để minh bạch nhật ký hành trình.

---

## 7. Quy tắc Virtual Pet (Non-Punitive & Immutable Milestones)

- **BR-PET01 (1 Goal – 1 Pet độc lập):** Mỗi `Savings Goal` sở hữu một Virtual Pet riêng biệt (chọn loài `MOCHI` — Mèo Mây, `KITSUNE` — Cáo Sakura, hoặc `POKO` — Rùa Ngọc; đặt tên tùy chọn). Tiến độ của Goal A không ảnh hưởng tới Pet của Goal B.
- **BR-PET02 (5 Giai đoạn tiến hóa):**

| Stage | Ngưỡng tiến độ | Mã Milestone | Phần thưởng mở khóa |
| :---: | :---: | :--- | :--- |
| `0` | `0% – 24%` | `CREATED` | Trứng khởi đầu |
| `1` | `25% – 49%` | `PCT_25` | Nở sơ sinh + phụ kiện mầm lá / hoa / mai ngọc |
| `2` | `50% – 74%` | `PCT_50` | Năng động + khăn choàng |
| `3` | `75% – 99%` | `PCT_75` | Hào quang + đôi cánh |
| `4` | `100%` | `COMPLETED` | Trưởng thành huyền thoại + Vương miện kỷ niệm |

- **BR-PET03 (Mốc bất biến — Immutable Milestones):**
  - `highestStageUnlocked` là hàm đơn điệu không giảm (`newStage = max(oldStage, reachedStage)`).
  - Các bản ghi trong `pet_milestones` chỉ được thêm mới (`INSERT`), không bao giờ bị xóa khi người dùng rút tiền hoặc xóa giao dịch.
  - Hình ảnh hiển thị của Pet luôn phản ánh `highestStageUnlocked` đã đạt được, đảm bảo cảm giác an toàn tâm lý khi người dùng cần dùng tiền khẩn cấp.

---

## 8. Quy tắc Chi tiêu ngoài dự kiến & Nhận thức tài chính chủ động

### 8.1. Chi tiêu ngoài dự kiến (`Unexpected Expense`)
- **BR-U01:** Mọi khoản `EXPENSE` có `isPlanned = false` được ghi nhận bình thường vào ví chi tiêu (`SPENDING` hoặc ví đã chọn).
- **BR-U02:** Hệ thống **tuyệt đối không tự động trích tiền từ Goal Wallet** để bù đắp khoản chi ngoài dự kiến. Nếu người dùng muốn rút từ Goal, phải chủ động thực hiện `TRANSFER (Goal → Main)`.
- **BR-U03:** Giao diện sử dụng tông màu trung tính (*Warm Amber*), không dùng cảnh báo đỏ hay thông điệp trách móc.

### 8.2. Nhận thức tài chính chủ động (Proactive Financial Awareness)
- **BR-A01 (So sánh 3 tháng gần nhất):** Tính tổng chi tiêu tháng hiện tại so với trung bình 3 tháng liền trước (`Month -3`, `Month -2`, `Month -1`). Chỉ tính `EXPENSE` (`amount > 0`), loại trừ `INCOME` và `TRANSFER`. Nếu trung bình 3 tháng trước bằng `0`, `deltaPercent = null` (không chia cho 0). Xác định danh mục biến động mạnh nhất theo `|currentMonthAmount - prev3MonthAvg|`.
- **BR-A02 (Ngân sách theo nhóm danh mục — Budgets, Phase 2):**
  - Mỗi nhóm danh mục chi tiêu (`categoryGroup`) có thể thiết lập hạn mức tháng (`monthlyLimit > 0`).
  - Tính tỷ lệ tiêu thụ: `spentInMonth / monthlyLimit`.
  - Ngưỡng nhận thức chủ động (không chặn giao dịch):
    - `>= 80%` và `< 100%`: Gợi ý nhẹ nhàng (*"Đã dùng X% ngân sách tháng cho nhóm Y"*).
    - `>= 100%`: Thông báo trung tính kèm gợi ý điều chỉnh nhịp chi tiêu, không khóa quyền ghi nhận giao dịch thực tế.
- **BR-A03 (Giao dịch định kỳ — Recurring Transactions, Phase 2):**
  - Cho phép khai báo các khoản thu/chi/chuyển định kỳ (Hàng tuần, Hàng tháng, Hàng năm).
  - Nguyên tắc User-reported: Khi đến hạn (`nextRunEpochDay <= today`), hệ thống tạo nhắc nhở / hàng đợi xác nhận (hoặc tự động ghi nhận nếu người dùng bật `autoPost` và ví nguồn đủ số dư; nếu không đủ số dư thì chuyển sang trạng thái chờ xác nhận, không làm âm ví).

---

## 9. Quy tắc Tổng tài sản (Total Recorded Assets — No Double-Counting)

- **BR-TA01 (Công thức duy nhất):**
  $$\text{Total Recorded Assets} = \sum_{w \in \text{wallets}} w.\text{balance}$$
- **BR-TA02 (Cấm cộng trùng Goal Wallet):** Vì mỗi `Goal Wallet` là một hàng trong bảng `wallets` (`type = GOAL`), tổng tiền phân bổ vào Goals (`totalGoalAllocated`) **đã nằm bên trong** `Total Recorded Assets`. Tuyệt đối không tính `SUM(normalWallets) + SUM(goalWallets) + SUM(goals)`.
- **BR-TA03 (Tính bất biến với Transfer):** Mọi giao dịch `TRANSFER` (kể cả nạp/rút Goal) có tổng biến động bằng `0` trên `Total Recorded Assets`. Chỉ `INCOME` làm tăng và `EXPENSE` làm giảm tổng tài sản.

---

## 10. Quy tắc Bảo mật cục bộ (Local Security: PIN, Biometric & Recovery Code)

- **BR-S01 (Mã PIN 4 chữ số):**
  - Người dùng tùy chọn bật khóa ứng dụng bằng mã PIN 4 chữ số (`^\d{4}$`).
  - Tuyệt đối không lưu mã PIN dạng văn bản thuần (plaintext). Hệ thống tạo `salt` ngẫu nhiên 16 byte (`SecureRandom`) và lưu `SHA-256("$salt:$pin")` trong `SharedPreferences` chế độ `MODE_PRIVATE`.
  - Muốn tắt hoặc đổi PIN bắt buộc phải xác thực PIN hiện tại (hoặc dùng Recovery Code nếu quên).
- **BR-S02 (Sinh trắc học — BiometricPrompt):**
  - Chỉ có thể bật sinh trắc học khi mã PIN đã được thiết lập (`isPinEnabled == true`).
  - Nếu người dùng tắt PIN, sinh trắc học tự động bị tắt theo.
  - Khi xác thực sinh trắc học thất bại hoặc thiết bị thay đổi cảm biến, người dùng luôn có thể fallback về nhập mã PIN.
- **BR-S03 (Mã khôi phục cục bộ — Recovery Code):**
  - Vì ứng dụng 100% Local-first (không có tài khoản cloud/email để gửi OTP), khi người dùng thiết lập PIN lần đầu, hệ thống sinh một **Recovery Code** ngẫu nhiên (VD: định dạng 12 ký tự `XXXX-XXXX-XXXX` dễ ghi chép) và hiển thị **1 lần duy nhất** để người dùng lưu lại an toàn.
  - Hệ thống chỉ lưu `SHA-256("$recoverySalt:$normalizedCode")` trên thiết bị.
  - Khi quên PIN, người dùng nhập đúng Recovery Code → hệ thống cho phép đặt lại PIN mới và sinh Recovery Code mới (vô hiệu hóa mã cũ).
  - Nếu người dùng quên cả PIN lẫn Recovery Code, không có cửa hậu (backdoor) cục bộ; người dùng chỉ có thể xóa dữ liệu ứng dụng (hoặc khôi phục từ bản sao lưu JSON đã xuất trước đó).

---

## 11. Ma trận Edge Cases & Xử lý chuẩn

| Mã | Tình huống biên (Edge Case) | Hành vi hệ thống bắt buộc |
| :--- | :--- | :--- |
| **EC-01** | Chi tiêu `EXPENSE` vượt quá số dư ví đang chọn | Chặn lưu, hiển thị số dư hiện có của ví, gợi ý chuyển tiền từ `Main Wallet` sang trước. |
| **EC-02** | Nạp tiền vào Goal vượt quá số dư `Main Wallet` | Chặn lưu, hiển thị số dư `Main Wallet`, gợi ý ghi nhận `INCOME` hoặc rút từ ví nhánh khác về `Main`. |
| **EC-03** | Chuyển tiền trực tiếp `Spending → Goal` hoặc `Goal A → Goal B` | Từ chối tại Repository (`BR-T09`); UI Transfer luôn khóa ít nhất 1 đầu là `Main Wallet`. |
| **EC-04** | Xóa 1 khoản `INCOME` đã được chuyển sang `Spending` hoặc đã chi tiêu hết | `Negative-Balance Guard` phát hiện `Main.balance < tx.amount` → Chặn xóa và giải thích rõ. |
| **EC-05** | Sửa khoản `EXPENSE` từ `50k` lên `500k` khi ví chỉ còn `100k` | Tổng chênh lệch `-450k` làm ví `< 0` → Rollback, chặn lưu, giữ nguyên giao dịch cũ. |
| **EC-06** | Nạp tiền vào Goal vượt quá `targetAmount` (VD: `22.5tr / 20tr`) | Cho phép nạp; `displayProgressPercent = 100`, `remainingAmount = 0`, `isOverTarget = true`, hiển thị chính xác `22.500.000đ`. |
| **EC-07** | Nạp 1 lần từ `0%` lên `100%` | Mở khóa đồng thời cả 4 mốc `PCT_25`, `PCT_50`, `PCT_75`, `COMPLETED`, đặt `highestStageUnlocked = 4`, `status = COMPLETED`. |
| **EC-08** | Rút toàn bộ tiền từ Goal đang ở `75%` về `0đ` | Cho phép rút về `Main`; tiến độ về `0%`, `Savings Plan` tính lại; Pet giữ nguyên Stage `3` và toàn bộ mốc đã mở khóa. |
| **EC-09** | Rút tiền từ Goal đã `COMPLETED` để sử dụng | Cho phép rút về `Main`; giữ nguyên `status = COMPLETED` và `completedAt`, ghi thêm milestone `POST_COMPLETE_WITHDRAW`. |
| **EC-10** | Goal quá hạn (`deadlineEpochDay < todayEpochDay`) | `daysRemaining` được kẹp tối thiểu `= 1` để tránh chia cho 0; hiển thị nhãn trạng thái quá hạn màu trung tính. |
| **EC-11** | Tạo Goal không đặt `deadline` | `deadlineEpochDay = null`; ẩn thẻ `Savings Plan`, vẫn theo dõi tiến độ % và Pet bình thường. |
| **EC-12** | Archive ví đang còn số dư `> 0` hoặc Archive ví `MAIN`/`SPENDING` | Chặn thao tác và hướng dẫn chuyển hết số dư về `MAIN` (với ví nhánh). |
| **EC-13** | Nhập nhanh NLP chuỗi mơ hồ (VD: `"mua đồ 200k"`, `"ăn sáng"`) | Gắn cờ `isUncertain = true`, hiển thị Preview Card và yêu cầu người dùng chọn danh mục / bổ sung số tiền trước khi lưu. |
| **EC-14** | Tháng hiện tại có chi tiêu nhưng 3 tháng trước bằng `0đ` | `previousThreeMonthAvg = 0`, `deltaPercent = null` (hiển thị *"Chưa có dữ liệu 3 tháng trước"* thay vì `Infinity%` hay `NaN`). |
| **EC-15** | Khôi phục bản sao lưu JSON bị hỏng định dạng hoặc sai `schemaVersion` | Validate toàn bộ JSON trước khi mở transaction; nếu lỗi thì hủy bỏ hoàn toàn, không xóa hay làm hỏng dữ liệu hiện có trên máy. |
