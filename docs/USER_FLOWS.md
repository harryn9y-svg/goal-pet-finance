# USER FLOWS — GoalPet Finance

Tài liệu mô tả các luồng tương tác người dùng cốt lõi, gắn chặt với các quy tắc toàn vẹn dữ liệu và mô hình ví Hub-and-Spoke.

---

## Flow 1: Onboarding & First Goal Setup

**Mục tiêu:** Đưa người dùng vào trạng thái có thể sử dụng ngay trong dưới 60 giây, hiểu rõ định vị *Goal-first* và *Local-first*.

```
[App Launch (First Time)]
    │
    ▼
[1. Welcome Screen]
  - Thông điệp: "Tiết kiệm cho điều bạn thực sự mong muốn"
  - Ghi chú minh bạch: "Dữ liệu lưu cục bộ trên máy • Bạn tự ghi nhận, không kết nối ngân hàng"
    │ (Tiếp tục)
    ▼
[2. Setup Wallets (Tùy chọn nhập số dư ban đầu)]
  - Hệ thống tạo sẵn: Main Wallet + 3 ví nhỏ (Tiêu dùng, Tiết kiệm, Đầu tư)
  - Cho phép nhập nhanh số dư ban đầu (hoặc để 0đ và nhập sau)
    │ (Tiếp tục / Bỏ qua)
    ▼
[3. Create First Savings Goal]
  - Nhập Tên Goal, Target Amount, Deadline, Lý do ("Vì sao mục tiêu này quan trọng?")
  - Chọn Virtual Pet đồng hành & đặt tên Pet
  - Hệ thống tự động tạo Goal Wallet riêng cho Goal này
    │ (Hoàn tất)
    ▼
[Home / Goals Tab] — Hiển thị Goal đầu tiên + Pet chào mừng (Milestone: Goal Created)
```

---

## Flow 2: Create Savings Goal (Tạo mục tiêu mới)

1. Từ tab **Goals**, người dùng chạm nút **+ Tạo mục tiêu**.
2. Nhập thông tin:
   - Tên mục tiêu (bắt buộc), Icon/Ảnh, Lý do quan trọng (tùy chọn nhưng khuyến khích).
   - Số tiền mục tiêu `Target Amount` (> 0, bắt buộc).
   - Ngày hoàn thành dự kiến `Deadline` (tùy chọn; nếu có, hệ thống tính ngay bản xem trước **Savings Plan**: mức tiết kiệm trung bình/ngày, /tuần, /tháng).
   - Chọn **Virtual Pet** riêng cho Goal này (mỗi Goal 1 Pet độc lập).
3. Chạm **Tạo mục tiêu**:
   - Database transaction nguyên tử tạo đồng thời: `SavingsGoal` + `GoalWallet` (số dư `0đ`, gắn 1-1) + `VirtualPet` (trạng thái khởi đầu) + `MilestoneEvent(GOAL_CREATED)`.
4. Điều hướng thẳng vào **Goal Detail** với lời chào từ Pet mới.

---

## Flow 3: Deposit into Goal (Nạp tiền vào mục tiêu)

1. Người dùng mở **Goal Detail** → chạm **Nạp tiền** (hoặc từ Quick Add → Transfer).
2. Màn hình **Deposit Sheet** hiển thị:
   - Nguồn cố định: **Main Wallet** (kèm số dư khả dụng hiện tại).
   - Đích cố định: **Goal Wallet** của Goal đang chọn.
   - Ô nhập số tiền + các chip gợi ý nhanh (ví dụ: mức tiết kiệm tuần/tháng theo kế hoạch).
   - Bản xem trước trực tiếp: `Tiến độ: 40% → 48%` và kế hoạch còn lại sau khi nạp.
3. Validation:
   - Nếu `Amount <= 0` → báo lỗi nhập liệu.
   - Nếu `Amount > MainWallet.balance` → chặn lưu, hiển thị rõ số dư Main Wallet hiện có và gợi ý nạp `Income` vào Main Wallet hoặc chuyển từ ví nhỏ khác về Main trước.
4. Xác nhận lưu:
   - Tạo 1 giao dịch `Transfer (Main → GoalWallet)`.
   - `MainWallet -= Amount`, `GoalWallet += Amount`. `Total Assets` không đổi.
   - Tính lại `Goal Progress`, `Remaining Amount`, và `Savings Plan`.
   - Kiểm tra mốc Pet (`25%`, `50%`, `75%`, `100%`): nếu lần đầu vượt mốc → ghi nhận `MilestoneEvent` bất biến + hiển thị celebration nhẹ nhàng từ Pet.
   - Nếu đạt `>= 100%` → chuyển Goal sang `Completed`, lưu sự kiện hoàn thành và mở khóa trạng thái trưởng thành của Pet.

---

## Flow 4: Withdraw from Goal (Rút tiền từ mục tiêu)

1. Người dùng mở **Goal Detail** → chạm **Rút tiền**.
2. Màn hình **Withdraw Sheet** hiển thị rõ ràng, trung tính (không gây cảm giác tội lỗi):
   - Nguồn: **Goal Wallet** của Goal này (kèm số dư hiện tại).
   - Đích: **Main Wallet** (bắt buộc theo quy tắc Hub-and-Spoke).
   - Lý do rút (tùy chọn, giúp người dùng nhớ ngữ cảnh).
   - Ghi chú minh bạch: *"Thành tựu và lịch sử Pet của bạn vẫn được giữ nguyên."*
3. Validation: `0 < Amount <= GoalWallet.balance`.
4. Xác nhận lưu:
   - Tạo 1 giao dịch `Transfer (GoalWallet → Main)`.
   - `GoalWallet -= Amount`, `MainWallet += Amount`.
   - Cập nhật lại `Goal Progress` và `Savings Plan`.
   - **Không xóa** bất kỳ `MilestoneEvent` nào đã đạt. Nếu Goal đã `Completed` trước đó, lưu riêng sự kiện rút tiền sau hoàn thành, giữ nguyên dấu mốc hoàn thành lịch sử.

---

## Flow 5: Transfer Between Two Goals (Chuyển tiền giữa 2 mục tiêu)

Do quy tắc không chuyển trực tiếp giữa 2 ví nhỏ:
1. Người dùng rút từ `Goal Wallet A → Main Wallet` (Giao dịch Transfer #1).
2. Người dùng nạp từ `Main Wallet → Goal Wallet B` (Giao dịch Transfer #2).
- *UX hỗ trợ:* Khi người dùng xem màn hình Transfer, hệ thống giải thích ngắn gọn vai trò trung tâm của `Main Wallet` để dòng tiền luôn minh bạch và dễ đối soát.

---

## Flow 6: Quick Transaction Entry (Nhập giao dịch nhanh & Ngôn ngữ tự nhiên)

1. Người dùng chạm nút **Quick Add (`+`)** từ bất kỳ tab nào.
2. **Cách A — Nhập nhanh bằng ngôn ngữ tự nhiên:**
   - Gõ: `"ăn sáng 35k"` hoặc `"lương 15tr"`.
   - Hệ thống phân tích và hiển thị **Preview Card** (chưa tự lưu):
     - Loại: `Expense` | Số tiền: `35.000đ` | Ví: `Spending Wallet` | Danh mục: `Ăn uống → Ăn sáng`.
   - Nếu thiếu thông tin hoặc mơ hồ (VD: `"mua đồ 200k"`): hệ thống giữ nguyên ô chưa rõ và hỏi người dùng chọn Danh mục/Ví trước khi lưu, **không tự đoán ngầm**.
3. **Cách B — Nhập theo Form 3 tab (`Chi tiêu` | `Thu nhập` | `Chuyển ví`):**
   - **Chi tiêu (Expense):** Chọn số tiền → mặc định `Spending Wallet` → chọn Danh mục 2 cấp (`Group → Detail`) → chọn **Đã dự tính (`Planned`)** hoặc **Ngoài dự kiến (`Unexpected`)** → Ghi chú → Lưu.
   - **Thu nhập (Income):** Chọn số tiền → cố định vào `Main Wallet` → chọn Income Category → Lưu.
   - **Chuyển ví (Transfer):** Một đầu luôn là `Main Wallet`, đầu kia là 1 ví nhỏ (Spending/Investment/Custom/Goal Wallet) → nhập số tiền (≤ số dư ví nguồn) → Lưu.

---

## Flow 7: Unexpected Expense & Proactive Financial Awareness (Phase 2 Loop)

```
[Lưu Expense có nhãn "Unexpected"]
    │
    ▼
[Giao dịch được ghi nhận bình thường vào Spending Wallet]
  (KHÔNG tự động trừ tiền từ Goal Wallet)
    │
    ▼
[Đánh giá ngưỡng tác động]
  - Giao dịch nhỏ, không ảnh hưởng đáng kể → Không làm phiền.
  - Giao dịch có ý nghĩa (ảnh hưởng ngân sách/dòng tiền rảnh để nạp Goal) →
    │
    ▼
[Pet Awareness Card (Tôn trọng, không phán xét)]
  - "Khoản chi ngoài dự kiến 2.500.000đ có thể làm chậm mục tiêu Laptop khoảng 3 tuần."
  - Đề xuất phương án (người dùng tự chọn hoặc bỏ qua):
    1. Chia đều bù thêm +250.000đ/tháng
    2. Gia hạn Deadline thêm 1 tháng
    3. Giữ nguyên kế hoạch hiện tại
```

---

## Flow 8: Edit / Delete Transaction & Archive Wallet/Goal

- **Edit / Delete Transaction:**
  - Trước khi áp dụng thay đổi, hệ thống mô phỏng lại số dư các ví liên quan.
  - Nếu việc sửa/xóa làm bất kỳ ví nào bị âm số dư → **chặn thao tác** và thông báo cụ thể ví nào sẽ bị âm.
  - Nếu hợp lệ → cập nhật nguyên tử số dư ví, Goal Progress và Savings Plan.
- **Archive Wallet / Goal:**
  - Nếu ví hoặc Goal đã có giao dịch → ẩn nút "Xóa vĩnh viễn", chỉ cho phép **Lưu trữ (Archive)**.
  - Toàn bộ lịch sử giao dịch và lịch sử milestone của Pet vẫn được bảo toàn để tra cứu và tính toán lịch sử chính xác.
