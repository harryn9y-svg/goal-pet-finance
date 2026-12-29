# INFORMATION ARCHITECTURE & DESIGN SYSTEM — GoalPet Finance

**Định vị:** Goal-first Personal Finance App (Android, Local-first)  
**Thông điệp:** *"Save for what matters – Tiết kiệm cho điều bạn thực sự mong muốn."*

---

## 1. Navigation Structure

Ứng dụng sử dụng **Bottom Navigation Bar (4 tab)** kết hợp **Floating Quick Add (`+`)** để ghi nhận giao dịch nhanh từ mọi tab chính mà không làm mất vị trí cuộn hiện tại.

```
App Root
├── Onboarding Flow (lần đầu cài đặt, có thể bỏ qua bước phụ)
│   ├── Welcome & Positioning ("Save for what matters", Local-first, User-reported)
│   ├── Initial Wallet Setup (Main / Spending / Savings / Investment)
│   └── Create First Savings Goal + Choose Companion Pet
│
└── Main App Shell (Bottom Navigation + Quick Add FAB)
    ├── Tab 1: Goals (Home — Trung tâm sản phẩm)
    │   ├── Goal Detail
    │   │   ├── Deposit / Withdraw Sheet (Main Wallet <-> Goal Wallet)
    │   │   ├── Edit Goal / Pause / Archive
    │   │   └── Pet Detail (Hành trình & Milestones của Pet riêng)
    │   ├── Create Goal (Tự động tạo Goal Wallet + Virtual Pet)
    │   └── Completed Goals Archive (Kỷ niệm các Goal & Pet đã trưởng thành)
    │
    ├── Tab 2: Wallets (Quản lý dòng tiền Hub-and-Spoke)
    │   ├── Wallet Detail (Số dư, Lịch sử giao dịch ví, Archive)
    │   ├── Transfer Sheet (Bắt buộc qua Main Wallet)
    │   └── Create Custom Wallet
    │
    ├── Tab 3: Transactions (Sổ giao dịch toàn hệ thống)
    │   ├── Filter & Search Bar (Ngày, Ví, Loại giao dịch, Danh mục, Planned/Unexpected)
    │   ├── Transaction Detail / Edit / Delete
    │   └── Category Management (Expense 2 cấp Group → Detail; Income riêng)
    │
    ├── Tab 4: Insights (Phân tích & Dự báo)
    │   ├── Cashflow Overview (Income vs Expense theo Tuần / Tháng / Năm)
    │   ├── Category Breakdown & Top Expenses
    │   ├── Unexpected Expenses Review
    │   └── Goal Progress & Completion Forecast
    │
    ├── Global Quick Action: Add Transaction Modal / Bottom Sheet
    │   ├── Quick Natural Language Input ("ăn sáng 10k" → Preview & Confirm)
    │   └── Structured Tabs: Expense | Income | Transfer
    │
    └── Settings (Truy cập từ Top Bar ở Tab Goals / Insights)
        ├── Category Management
        ├── Currency & Display Format
        ├── Local Backup & Restore (JSON/SQLite)
        └── About & Data Disclaimer (Local-first, User-reported)
```

---

## 2. Information Hierarchy Principles

1. **Goal-first trên màn hình Home:** Không đặt biểu đồ chi tiêu chiếm vị trí trung tâm. Mở app lên người dùng thấy ngay các **Savings Goals đang hoạt động**, **Pet đồng hành**, **tiến độ %**, **số tiền còn thiếu** và **tổng tiền đã phân bổ vào Goals**.
2. **Tách bạch dữ liệu tài chính và cảm xúc:**
   - Số liệu tài chính (số dư, target, remaining, giao dịch) luôn hiển thị bằng font `tabular-nums`, độ tương phản cao, đơn vị tiền tệ rõ ràng (`12.500.000đ`).
   - Virtual Pet nằm ở vị trí đồng hành (avatar badge / companion card), hỗ trợ động lực mà không che lấp số liệu.
3. **Minh bạch mô hình Hub-and-Spoke:**
   - Mọi thao tác Nạp/Rút vào Goal đều ghi rõ chiều dòng tiền: `Ví chính (Main) → Ví mục tiêu Laptop` hoặc `Ví mục tiêu Laptop → Ví chính (Main)`.
   - Luôn hiển thị nhãn **"Dữ liệu tự ghi nhận trên thiết bị"** ở các màn hình tổng tài sản/Onboarding, tuyệt đối không gợi ý đồng bộ ngân hàng.
4. **Không phán xét / Không trừng phạt:**
   - Không dùng màu đỏ gay gắt hoặc icon cảnh báo tiêu cực cho khoản chi `Unexpected` hay khi người dùng rút tiền khỏi Goal.
   - Sử dụng tông **Warm Amber / Neutral Slate** cho trạng thái cần chú ý (`Unexpected`, `Paused`, `Overdue`) và ngôn ngữ đồng hành trung tính.

---

## 3. Visual Design System (Material 3 — Android)

### 3.1. Color Tokens

| Vai trò | Light Mode | Dark Mode | Ý nghĩa sử dụng |
| :--- | :--- | :--- | :--- |
| **Primary (Sage Emerald)** | `#1F7A5C` | `#5AD1A4` | Hành động chính, Goal Progress bar, nút Nạp tiền, Income tích cực |
| **Primary Container** | `#D6F5E8` | `#123D2E` | Nền badge tiến độ, thẻ nổi bật Goal, chip đang chọn |
| **Secondary (Warm Amber)** | `#C27803` | `#F5B841` | Milestone đạt được, nhãn `Unexpected` (trung tính, không buộc tội), Pet highlight |
| **Surface / Background** | `#F8FAF9` | `#0F1715` | Nền tổng thể dịu mắt, sạch sẽ |
| **Card Surface** | `#FFFFFF` | `#17221E` | Thẻ Goal, thẻ Ví, nhóm giao dịch |
| **Border / Hairline** | `#E2EAE7` | `#263731` | Phân tách tinh tế, hạn chế bóng đổ nặng |
| **Text Primary** | `#14211D` | `#E7F0EC` | Tiêu đề, số tiền chính |
| **Text Secondary** | `#4F635C` | `#A7B8B1` | Nhãn phụ, ngày tháng, số tiền còn thiếu |
| **Neutral Expense Accent** | `#3B5B76` | `#8BB3D6` | Chi tiêu bình thường (thay vì đỏ gây căng thẳng) |
| **Transfer Accent** | `#5C6BC0` | `#9FA8DA` | Chuyển tiền nội bộ giữa Main Wallet và ví nhỏ |
| **Error (Validation only)** | `#BA1A1A` | `#FFB4AB` | Chỉ dùng cho lỗi nhập liệu/nghiệp vụ (ví dụ: vượt số dư hiện có) |

### 3.2. Typography & Financial Formatting

- **Font family:** Roboto / Sans-serif hệ thống Android với `fontFeatureSettings = "tnum"` (`tabular-nums`) cho mọi con số tài chính để thẳng hàng khi cuộn danh sách.
- **Scale:**
  - `Display Amount`: 28sp SemiBold (Tổng tài sản, Số dư Goal chi tiết)
  - `Headline`: 22sp SemiBold (Tiêu đề màn hình)
  - `Title`: 16sp SemiBold (Tên Goal, Tên Ví, Số tiền giao dịch)
  - `Body`: 14sp Regular (Mô tả, Lý do mục tiêu, Kế hoạch tiết kiệm)
  - `Label`: 12sp Medium (Badge, ngày, chip danh mục — không dùng nhỏ hơn 12sp)
- **Định dạng tiền tệ:** Dấu chấm phân tách hàng nghìn + `đ` (VD: `25.000.000đ`). Transfer dùng ký hiệu `⇄` thay vì `+`/`-` để phân biệt với Income (`+`) và Expense (`-`).

### 3.3. Layout & Mobile Ergonomics

- **Touch target tối thiểu:** `48dp × 48dp` cho mọi nút bấm và dòng tương tác.
- **Padding chuẩn:** `16dp` lề ngang màn hình, `12dp` khoảng cách giữa các card, `16dp` padding trong card, bo góc `16dp` cho card và `12dp` cho nút/input.
- **Hỗ trợ màn hình nhỏ (360dp width):** Ưu tiên bố cục dọc 1 cột cho Goal cards và Transaction rows; KPI summary tối đa 2 cột trên mobile.
- **State preservation:** Danh sách giao dịch dùng `LazyColumn` + paging/infinite scroll và giữ `LazyListState` khi điều hướng sang màn hình chi tiết rồi quay lại.
