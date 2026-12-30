# MVP ROADMAP & MILESTONE PLAN — GoalPet Finance

Tài liệu phân chia lộ trình phát triển thành 5 cột mốc (Milestones) rõ ràng từ lõi sổ cái đến các tính năng nhận thức tài chính chủ động Phase 2. Mỗi cột mốc bao gồm **Mục tiêu**, **Phụ thuộc**, **Tiêu chí nghiệm thu (Acceptance Criteria)** và **Kịch bản kiểm thử (Test Cases)**.

---

## Tổng quan lộ trình

```mermaid
flowchart LR
    M1["M1: Core Ledger & Wallets"] --> M2["M2: Goals & Canvas Virtual Pet"]
    M1 --> M3["M3: Transactions, NLP & Insights"]
    M2 --> M4["M4: Security, i18n, Onboarding & Backup"]
    M3 --> M4
    M4 --> M5["M5 (Phase 2): Proactive Awareness, Recurring & Budgets"]
```

---

## Milestone 1 (M1): Core Ledger & Wallets (Hub-and-Spoke)

### Mục tiêu (Goals)
- Khởi tạo dự án Android (Kotlin + Jetpack Compose + Material 3 + Room + KSP).
- Xây dựng hệ thống Ví Hub-and-Spoke (`MAIN`, `SPENDING`, `SAVINGS`, `INVESTMENT`, `CUSTOM`) và sổ cái giao dịch nguyên tử (`INCOME`, `EXPENSE`, `TRANSFER`).
- Đảm bảo bất biến số dư không âm (`balance >= 0`) và công thức `Total Recorded Assets` không cộng trùng.

### Phụ thuộc (Dependencies)
- Hoàn tất thiết kế `BUSINESS_RULES.md`, `DATA_MODEL.md` (Room v1), `INFORMATION_ARCHITECTURE.md`.

### Tiêu chí nghiệm thu (Acceptance Criteria)
1. Tự động khởi tạo 4 ví mặc định (`MAIN`, `SPENDING`, `SAVINGS`, `INVESTMENT`) và bộ danh mục 2 cấp khi mở app lần đầu.
2. `INCOME` luôn cộng vào `MAIN`; `EXPENSE` mặc định trừ `SPENDING`, chặn nếu vượt số dư.
3. `TRANSFER` bắt buộc 1 đầu là `MAIN`, chặn chuyển trực tiếp giữa 2 ví nhánh.
4. Hỗ trợ tạo ví `CUSTOM` và `Archive` ví nhánh (chỉ khi `balance == 0`, cấm archive `MAIN`/`SPENDING`).
5. `Total Recorded Assets` luôn bằng đúng tổng số dư tất cả các ví và không thay đổi khi thực hiện `TRANSFER`.

### Kịch bản kiểm thử (Test Cases)
- **TC-M1-01:** Ghi `INCOME` 10.000.000đ → `Main = 10.000.000đ`, `Total Assets = 10.000.000đ`.
- **TC-M1-02:** Ghi `TRANSFER` 4.000.000đ `Main → Spending` → `Main = 6.000.000đ`, `Spending = 4.000.000đ`, `Total Assets` giữ nguyên `10.000.000đ`.
- **TC-M1-03:** Thử `TRANSFER` `Spending → Savings` → Hệ thống từ chối kèm thông báo quy tắc Hub-and-Spoke.
- **TC-M1-04:** Thử `EXPENSE` 5.000.000đ từ `Spending` (đang có 4.000.000đ) → Bị chặn, số dư không đổi.
- **TC-M1-05:** Thử `Archive` ví `Savings` khi còn 500.000đ → Bị chặn; chuyển 500.000đ về `Main` rồi `Archive` → Thành công, lịch sử giao dịch vẫn giữ nguyên.

---

## Milestone 2 (M2): Savings Goals & Compose Canvas Virtual Pet

### Mục tiêu (Goals)
- Đặt **Savings Goals** làm màn hình Home (Tab 1) theo định vị Goal-first.
- Liên kết 1-1 `GoalEntity ↔ Goal Wallet` (Single Source of Truth qua `GoalWithBalance`).
- Xây dựng hệ thống **Virtual Pet vẽ bằng Compose Canvas** (3 loài `MOCHI`, `KITSUNE`, `POKO` × 5 giai đoạn tiến hóa `0..4`), hoàn toàn không trừng phạt với bảng `pet_milestones` bất biến.

### Phụ thuộc (Dependencies)
- **M1** (Cơ chế `TRANSFER` qua `MAIN` và bảng `wallets`).

### Tiêu chí nghiệm thu (Acceptance Criteria)
1. Tạo Goal mới tự động tạo đồng thời `Goal Wallet` (`balance = 0`), `GoalEntity` và milestone `CREATED`.
2. Cấm ghi `EXPENSE` trực tiếp từ `Goal Wallet`.
3. Nạp (`Main → Goal`) và Rút (`Goal → Main`) cập nhật ngay `currentBalance`, `remainingAmount`, `displayProgressPercent` (giới hạn hiển thị `0..100%`) và `Savings Plan` (`/ngày`, `/tuần`, `/tháng`).
4. Khi vượt 100% (`currentBalance > targetAmount`), thanh tiến độ hiển thị `100%`, `remaining = 0`, số dư thực tế vẫn hiển thị chính xác.
5. Chạm mốc `25%`, `50%`, `75%`, `100%` tự động ghi `PetMilestoneEntity` và nâng `highestStageUnlocked`. Khi chạm `100%`, Goal chuyển sang `COMPLETED`.
6. Rút tiền (kể cả rút sau khi `COMPLETED`) **không** làm giảm `highestStageUnlocked`, **không** xóa milestone; rút sau hoàn thành ghi thêm `POST_COMPLETE_WITHDRAW`.
7. Virtual Pet render mượt bằng `Canvas` với animation idle và phản hồi khi chạm.

### Kịch bản kiểm thử (Test Cases)
- **TC-M2-01:** Tạo Goal 20.000.000đ (deadline +300 ngày) → Sinh `Goal Wallet` 0đ, Pet ở Stage 0, có milestone `CREATED`.
- **TC-M2-02:** Nạp 10.000.000đ (50%) trong 1 lần → Mở khóa cả `PCT_25` và `PCT_50`, `highestStageUnlocked = 2`.
- **TC-M2-03:** Rút 8.000.000đ từ Goal về `Main` (còn 10%) → Tiến độ về `10%`, `Savings Plan` tính lại, nhưng Pet vẫn giữ Stage 2 và đủ mốc `PCT_25`, `PCT_50`.
- **TC-M2-04:** Nạp lên 22.500.000đ / 20.000.000đ → `displayProgressPercent == 100`, `isOverTarget == true`, `currentBalance == 22.500.000đ`, `status == COMPLETED`.
- **TC-M2-05:** Rút 20.000.000đ từ Goal đã `COMPLETED` để mua hàng → `status` vẫn là `COMPLETED`, thêm sự kiện `POST_COMPLETE_WITHDRAW`.

---

## Milestone 3 (M3): Transactions, Quick NLP, Insights & Charts

### Mục tiêu (Goals)
- Xây dựng sổ giao dịch đầy đủ (Tab 3) với lọc/tìm kiếm, nhãn `Planned` vs `Unexpected`, và chỉnh sửa/xóa giao dịch an toàn (`Negative-Balance Guard`).
- Triển khai **Quick Add (`+`)** với bộ phân tích ngôn ngữ tự nhiên tiếng Việt (`parseQuickTransaction`) luôn có bước Preview & Confirm.
- Xây dựng màn hình **Insights (Tab 4)** với biểu đồ Donut phân bổ danh mục (`ExpensePieChart`) và so sánh chi tiêu tháng hiện tại so với trung bình 3 tháng trước (`ThreeMonthComparison`).

### Phụ thuộc (Dependencies)
- **M1** (Sổ cái giao dịch & danh mục 2 cấp).

### Tiêu chí nghiệm thu (Acceptance Criteria)
1. Nhập nhanh `"ăn sáng 35k"` nhận diện đúng `EXPENSE`, `35.000đ`, `Spending Wallet`, `Ăn uống → Ăn sáng`; `"lương 18tr"` nhận diện `INCOME`, `18.000.000đ`, `Main Wallet`.
2. Chuỗi mơ hồ (`"mua đồ 200k"`) gắn `isUncertain = true` và yêu cầu xác nhận trước khi lưu.
3. Sửa và xóa giao dịch chạy trong `db.withTransaction`; chặn thao tác nếu làm bất kỳ ví nào âm số dư.
4. Chi tiêu `Unexpected` (`isPlanned = false`) hiển thị badge Warm Amber trung tính, không ảnh hưởng `Goal Wallet`.
5. Insights hiển thị Donut Chart theo tháng/toàn thời gian và biểu đồ cột 4 tháng (`Month -3 .. Current`) kèm phần trăm chênh lệch và danh mục biến động lớn nhất.
6. Nút nạp dữ liệu mẫu (`seedDemoData`) tạo sẵn lịch sử 4 tháng để người dùng trải nghiệm ngay Insights & Pet.

### Kịch bản kiểm thử (Test Cases)
- **TC-M3-01:** Xóa khoản `INCOME` 10tr khi `Main` chỉ còn 2tr → Bị chặn bởi `Negative-Balance Guard`.
- **TC-M3-02:** Sửa khoản `EXPENSE` từ 100k thành 500k khi `Spending` còn 200k → Bị chặn, số dư giữ nguyên.
- **TC-M3-03:** Kiểm tra `calculateThreeMonthComparison` với dữ liệu vắt qua giao thừa (Tháng 11, 12 năm cũ → Tháng 1, 2 năm mới) → Trả về đúng 4 tháng liên tiếp.
- **TC-M3-04:** Kiểm tra `calculateThreeMonthComparison` khi 3 tháng trước = 0đ → `deltaPercent == null`, UI không crash hay hiện `Infinity%`.

---

## Milestone 4 (M4): Local Security, i18n, Onboarding & SAF Backup/Restore

### Mục tiêu (Goals)
- Bảo vệ dữ liệu tài chính cục bộ bằng mã PIN 4 số (Salted SHA-256), sinh trắc học (`BiometricPrompt`) và **Recovery Code** cục bộ.
- Hỗ trợ song ngữ Việt / Anh (`VI` / `EN`) và đa tiền tệ (`VND`, `USD`, `EUR`, `JPY`) qua `CompositionLocal`.
- Hoàn thiện luồng **Onboarding** lần đầu (< 60 giây) và **Local JSON Backup / Restore** qua Android SAF.

### Phụ thuộc (Dependencies)
- **M2** và **M3**.

### Tiêu chí nghiệm thu (Acceptance Criteria)
1. Thiết lập PIN sinh salt ngẫu nhiên 16 byte + Recovery Code hiển thị 1 lần; mở lại app yêu cầu mở khóa bằng PIN hoặc Biometric.
2. Quên PIN có thể đặt lại bằng Recovery Code hợp lệ mà không mất dữ liệu.
3. Đổi ngôn ngữ (`VI ↔ EN`) và tiền tệ (`VND / USD / EUR / JPY`) cập nhật tức thì toàn bộ màn hình.
4. Onboarding hướng dẫn thiết lập ví ban đầu và mục tiêu đầu tiên, cho phép bỏ qua bước phụ, và không lặp lại sau khi hoàn tất.
5. Xuất Backup JSON qua SAF và Khôi phục JSON thành công trên máy sạch hoặc ghi đè nguyên tử; file JSON sai định dạng bị từ chối an toàn.

### Kịch bản kiểm thử (Test Cases)
- **TC-M4-01:** Bật PIN → Tắt mở lại app → Hiện màn hình khóa; nhập sai PIN báo lỗi; nhập đúng PIN mở khóa.
- **TC-M4-02:** Bật Biometric khi chưa bật PIN → Không cho phép; tắt PIN khi đang bật Biometric → Biometric tự tắt theo.
- **TC-M4-03:** Nhập Recovery Code đúng → Đặt lại PIN mới thành công; Recovery Code cũ không còn hiệu lực.
- **TC-M4-04:** Xuất JSON → Thêm/xóa vài giao dịch → Khôi phục lại file JSON → Dữ liệu trở về khớp 100% (số dư, Goals, Milestones).
- **TC-M4-05:** Thử khôi phục file JSON thiếu trường bắt buộc hoặc bị cắt cụt → Báo lỗi, dữ liệu hiện tại trên máy còn nguyên vẹn.

---

## Milestone 5 (M5 — Phase 2): Proactive Awareness, Recurring Transactions & Budgets

### Mục tiêu (Goals)
- Nâng cấp Room Database từ `v1 → v2` với `Migration(1, 2)` không mất dữ liệu, bổ sung bảng `recurring_transactions` và `budgets`.
- Giúp người dùng nhận thức sớm nhịp chi tiêu và duy trì thói quen nạp Goal đều đặn theo phong cách đồng hành (không phán xét).

### Phụ thuộc (Dependencies)
- **M4** (Hoàn chỉnh MVP nền tảng & Backup/Restore v2).

### Tiêu chí nghiệm thu (Acceptance Criteria)
1. Migration `1 → 2` giữ nguyên toàn bộ 5 bảng cũ (`wallets`, `goals`, `transactions`, `categories`, `pet_milestones`).
2. Người dùng tạo/sửa/tạm dừng **Giao dịch định kỳ** (`WEEKLY`, `MONTHLY`, `YEARLY`); khi đến hạn, app hiển thị thẻ nhắc xác nhận (hoặc tự ghi nếu `autoPost = true` và ví nguồn đủ số dư).
3. Người dùng đặt **Ngân sách tháng** (`monthlyLimit`) cho từng nhóm danh mục chi tiêu; hiển thị thanh tiến độ tiêu thụ trong tháng và thông điệp nhận thức sớm khi chạm `80%` / `100%` (không khóa quyền nhập chi tiêu).
4. Insights tổng hợp thêm góc nhìn *Chi tiêu ngoài dự kiến (Unexpected)* theo tháng và gợi ý điều chỉnh nhẹ nhàng nếu nhịp chi tiêu ảnh hưởng tiến độ Goal.
5. Backup/Restore JSON v2 bao gồm đầy đủ `recurringTransactions` và `budgets`.

### Kịch bản kiểm thử (Test Cases)
- **TC-M5-01:** Nâng cấp DB từ v1 có sẵn dữ liệu lên v2 → Toàn bộ số dư ví, Goal và Milestone giữ nguyên 100%.
- **TC-M5-02:** Tạo lịch định kỳ `EXPENSE` 3.000.000đ tiền nhà hàng tháng với `autoPost = true` khi `Spending` chỉ có 1.000.000đ → Không làm âm ví, chuyển sang danh sách chờ xác nhận.
- **TC-M5-03:** Đặt ngân sách `Ăn uống = 2.000.000đ`, chi lũy kế trong tháng đạt `1.650.000đ` (82.5%) → Hiện thẻ nhận thức nhẹ nhàng màu Warm Amber; vẫn cho phép ghi thêm chi tiêu 500.000đ bình thường.
