# SCREEN SPECIFICATIONS — GoalPet Finance

Đặc tả chi tiết cho **11 màn hình ưu tiên** theo định hướng *Modern, Minimal, Friendly, Mobile-first (Android)*. Mỗi màn hình bao gồm: Mục đích, Bố cục Wireframe, Thành phần dữ liệu, Hành động chính và các trạng thái (`Empty`, `Loading`, `Error`).

---

## 1. Onboarding

- **Mục đích:** Giới thiệu định vị Goal-first & Local-first, khởi tạo ví mặc định và tạo Goal đầu tiên.
- **Bố cục (3 bước dạng Horizontal Pager có thanh tiến trình):**
  - *Bước 1 (Welcome):* Minh họa Pet & Goal, tiêu đề *"Tiết kiệm cho điều bạn thực sự mong muốn"*, 3 điểm tin cậy ngắn (Lưu cục bộ, Tự ghi nhận, Không phán xét), nút **Bắt đầu**.
  - *Bước 2 (Ví của bạn):* Danh sách Main Wallet + 3 ví nhỏ mặc định (Tiêu dùng, Tiết kiệm, Đầu tư), ô nhập số dư ban đầu tùy chọn, nút **Tiếp tục** / **Để sau**.
  - *Bước 3 (Mục tiêu đầu tiên):* Form rút gọn (Tên Goal, Số tiền mục tiêu, Deadline, chọn Pet), nút **Tạo mục tiêu & Bắt đầu**.
- **States:** Validation inline nếu nhập số âm; không bắt buộc thiết lập Budget.

---

## 2. Home / Goals (Tab 1 — Màn hình chính)

- **Mục đích:** Trung tâm theo dõi toàn bộ Savings Goals và Virtual Pets.
- **Wireframe Layout:**
  ```
  ┌─────────────────────────────────────────┐
  │ Chào buổi sáng            [⚙ Settings] │
  ├─────────────────────────────────────────┤
  │ [Summary Hero Card]                     │
  │ Tổng đã dành cho mục tiêu               │
  │ 18.500.000đ                             │
  │ 3 mục tiêu đang chạy • Mốc gần nhất:    │
  │ 🏆 Laptop đạt 50%                       │
  ├─────────────────────────────────────────┤
  │ Mục tiêu nổi bật          [+ Tạo mới]   │
  │ ┌─────────────────────────────────────┐ │
  │ │ [Pet Avatar]  Mua MacBook Pro       │ │
  │ │               Còn thiếu 12.500.000đ │ │
  │ │ ████████████░░░░░░  50%             │ │
  │ │ 12.500.000đ / 25.000.000đ • 10/2027 │ │
  │ │ [Nạp nhanh]                         │ │
  │ └─────────────────────────────────────┘ │
  │ [Danh sách các Goal đang hoạt động...]  │
  │ [Link: Xem mục tiêu đã hoàn thành (1)]  │
  └─────────────────────────────────────────┘
  │ (Goals)  Wallets  [+]  Trans.  Insights │
  ```
- **States:**
  - *Empty:* Minh họa nhẹ nhàng + nút nổi bật **"Tạo mục tiêu đầu tiên của bạn"**.
  - *Loading:* Skeleton cards cho Summary Hero và 2 Goal cards.
  - *Error:* Banner lỗi nhẹ kèm nút **Thử lại**.

---

## 3. Create Goal

- **Mục đích:** Tạo Savings Goal mới kèm Goal Wallet và Virtual Pet riêng.
- **Thành phần:**
  - Chọn Icon/Ảnh đại diện + Tên mục tiêu.
  - Ô **Lý do ("Vì sao mục tiêu này quan trọng?")** — giúp neo giữ động lực.
  - Số tiền mục tiêu (`Target Amount`) với định dạng số trực tiếp.
  - Ngày hoàn thành dự kiến (`Deadline` — date picker, có tùy chọn "Chưa xác định ngày").
  - **Live Savings Plan Card:** Tự động hiển thị gợi ý cần tiết kiệm mỗi ngày / tuần / tháng ngay khi người dùng nhập Target và Deadline.
  - **Chọn Virtual Pet:** Lưới chọn loài Pet (Mèo, Cáo, Rùa, Cây mầm...) + ô đặt tên Pet.
  - CTA cố định đáy màn hình: **Tạo mục tiêu**.
- **States:** Inline validation cho Tên trống, Target ≤ 0, Deadline trong quá khứ.

---

## 4. Goal Detail

- **Mục đích:** Theo dõi sâu tiến độ, kế hoạch tiết kiệm, Pet và lịch sử giao dịch của một Goal cụ thể.
- **Wireframe Layout:**
  - **Top Bar:** Nút Back, Tên Goal, Menu (`Chỉnh sửa`, `Tạm dừng`, `Lưu trữ`).
  - **Pet Companion Banner:** Hình ảnh Pet hiện tại, tên Pet, câu nhắn động viên trung tính, nút **Xem hành trình Pet →**.
  - **Progress Card:** Thanh tiến độ lớn (tối đa 100%), `Current Balance` (= số dư Goal Wallet), `Target Amount`, `Remaining Amount`, badge nếu nạp vượt mục tiêu.
  - **Primary Actions (2 nút song song):** `[+ Nạp tiền]` (Primary) và `[↙ Rút tiền]` (Outlined).
  - **Savings Plan Card:** Hiển thị tốc độ cần đạt (`2.000.000đ/tháng` • `465.000đ/tuần`), ngày dự kiến đạt theo tiến độ thực tế, và lý do mục tiêu.
  - **Goal Transaction History:** Danh sách giao dịch nạp/rút riêng của Goal Wallet này (lazy loaded).
- **States:**
  - *Completed State:* Banner kỷ niệm hoàn thành, ngày hoàn thành, Pet trưởng thành; vẫn giữ lịch sử giao dịch và cho phép rút tiền minh bạch nếu cần.
  - *Paused State:* Nhãn trung tính `Đang tạm dừng` + nút **Tiếp tục mục tiêu**.

---

## 5. Pet Detail

- **Mục đích:** Xem không gian kỷ niệm, cấp độ và toàn bộ lịch sử phát triển của Pet gắn với 1 Goal.
- **Thành phần:**
  - Showcase lớn của Virtual Pet (tên Pet, tên Goal gắn kết, trạng thái tiến hóa hiện tại).
  - **Evolution Track:** Thanh mốc `Khởi tạo → 25% → 50% → 75% → 100% Trưởng thành` (đánh dấu rõ các mốc đã mở khóa; không mất dấu tích khi rút tiền).
  - **Milestone Timeline:** Danh sách bất biến ghi nhận ngày giờ và sự kiện đạt từng mốc.
  - Thông điệp nguyên tắc: *"Pet lớn lên cùng từng khoản tiết kiệm thực tế của bạn."*

---

## 6. Wallet Overview (Tab 2)

- **Mục đích:** Toàn cảnh hệ thống ví và Tổng tài sản đã ghi nhận.
- **Wireframe Layout:**
  - **Total Recorded Assets Card:** Tổng số dư của **tất cả các ví** (không cộng trùng Goal), kèm phụ đề *"Tổng tài sản tự ghi nhận trên thiết bị"*, nút **Chuyển tiền**.
  - **Main Wallet Card (Nổi bật — Hub):** Số dư ví chính, vai trò điều phối thu nhập & chuyển ví.
  - **Nhóm Ví thường (Sub-wallets):** Tiêu dùng (`Spending`), Tiết kiệm (`Savings`), Đầu tư (`Investment`), và các `Custom Wallets` + nút **+ Thêm ví**.
  - **Nhóm Goal Wallets:** Liệt kê toàn bộ ví mục tiêu đang hoạt động (gắn icon Goal & tiến độ mini) để người dùng thấy rõ tiền Goal là một phần của hệ thống ví.
  - **Link nhỏ:** Ví đã lưu trữ (`Archived Wallets`).
- **States:** Empty state cho Custom/Goal Wallets; Loading skeleton.

---

## 7. Wallet Detail

- **Mục đích:** Kiểm tra chi tiết số dư và toàn bộ dòng tiền vào/ra của một ví.
- **Thành phần:**
  - Header số dư hiện tại, loại ví (Main / Spending / Custom / Goal Wallet), nhãn nếu ví thuộc Goal (có link nhảy sang Goal Detail).
  - Quick Actions theo đúng quy tắc Hub-and-Spoke:
    - Nếu là `Main Wallet`: **+ Thu nhập**, **⇄ Chuyển tiền**.
    - Nếu là `Spending Wallet`: **- Chi tiêu**, **⇄ Chuyển từ/về Ví chính**.
    - Nếu là `Goal Wallet`: **+ Nạp từ Ví chính**, **↙ Rút về Ví chính**.
  - Menu hành động: Đổi tên, **Lưu trữ ví** (chặn xóa cứng nếu đã có giao dịch).
  - Danh sách giao dịch của ví (group theo ngày, infinite scroll).

---

## 8. Add Transaction (Modal / Bottom Sheet toàn cục)

- **Mục đích:** Ghi nhận giao dịch nhanh trong ≤ 3 thao tác.
- **Thành phần:**
  - **Quick Natural Language Bar** ở trên cùng: ô nhập `"VD: ăn sáng 35k, cà phê 45k"` → tự phân tích và điền sẵn vào form bên dưới để người dùng kiểm tra/sửa trước khi lưu.
  - **Segmented Control 3 loại:** `Chi tiêu` | `Thu nhập` | `Chuyển ví`.
  - **Numpad / Amount Input lớn** với phím tắt nhanh (`000`, `k`).
  - **Các trường theo từng loại:**
    - *Chi tiêu:* Ví (mặc định `Spending Wallet`), Danh mục 2 cấp (`Group → Detail`), Toggle **Đã dự tính (`Planned`) / Ngoài dự kiến (`Unexpected`)**, Ngày, Ghi chú.
    - *Thu nhập:* Ví nhận cố định `Main Wallet`, Danh mục thu nhập, Ngày, Ghi chú.
    - *Chuyển ví:* Chiều chuyển luôn có 1 đầu là `Main Wallet` và 1 đầu là ví nhỏ/Goal Wallet.
  - **Error Feedback:** Chặn lưu ngay nếu số tiền vượt quá số dư ví nguồn (hiển thị rõ số dư khả dụng).

---

## 9. Transaction History (Tab 3)

- **Mục đích:** Tra cứu, lọc, chỉnh sửa và quản lý toàn bộ lịch sử thu/chi/chuyển ví.
- **Thành phần:**
  - **Search Bar** (tìm theo ghi chú, danh mục, tên ví) + **Filter Chips** (Thời gian, Loại: Thu/Chi/Chuyển, Ví, Danh mục, Chỉ xem `Unexpected`).
  - **Period Summary Strip:** Tổng Thu | Tổng Chi (không tính Transfer).
  - **Danh sách giao dịch nhóm theo ngày:**
    - Mỗi dòng hiển thị: Icon danh mục, Tên chi tiết (`Ăn sáng`), Ví (`Tiêu dùng`), badge nhỏ `Ngoài dự kiến` (nếu có), và Số tiền (`-35.000đ` / `+15.000.000đ` / `⇄ 2.000.000đ`).
    - Dùng lazy loading / infinite scroll, **giữ nguyên vị trí cuộn** khi bấm vào xem/sửa chi tiết rồi quay lại.
  - Chạm vào 1 dòng → Mở **Transaction Detail / Edit / Delete Sheet**.
- **States:** Empty (chưa có giao dịch hoặc không khớp bộ lọc), Loading spinner ở cuối danh sách khi tải thêm trang.

---

## 10. Insights (Tab 4)

- **Mục đích:** Cung cấp bức tranh dòng tiền, chi tiêu ngoài dự kiến và dự báo tiến độ hoàn thành Goal.
- **Thành phần:**
  - **Time Range Selector:** Tuần | Tháng | Năm (kèm so sánh kỳ trước).
  - **Cashflow Card:** Biểu đồ cột so sánh Thu nhập vs Chi tiêu + Tỷ lệ tiết kiệm thực tế.
  - **Goal Progress & Forecast Card:** Bảng dự báo ngày hoàn thành của từng Goal dựa trên tốc độ nạp trung bình hiện tại so với Deadline.
  - **Category Breakdown:** Biểu đồ tỷ trọng chi tiêu theo Group + Top Expenses.
  - **Unexpected Expenses Card:** Tổng hợp các khoản chi ngoài dự kiến trong kỳ (tông trung tính, mang tính thông tin).
- **States:** Empty state hướng dẫn ghi nhận vài giao dịch đầu tiên để mở khóa biểu đồ.

---

## 11. Settings

- **Mục đích:** Quản lý danh mục, cấu hình hiển thị, sao lưu dữ liệu cục bộ và thông tin minh bạch.
- **Thành phần:**
  - **Quản lý danh mục:** Chỉnh sửa, thêm, ẩn, sắp xếp Danh mục Chi tiêu (2 cấp) và Danh mục Thu nhập.
  - **Hiển thị & Tiền tệ:** Đơn vị tiền tệ (VND), Giao diện (Sáng / Tối / Theo hệ thống).
  - **Dữ liệu cục bộ (Local-first):**
    - Xuất bản sao lưu (`Export JSON/DB`).
    - Khôi phục dữ liệu (`Import Backup`).
    - Thông báo minh bạch: *"Toàn bộ dữ liệu được lưu trữ cục bộ trên thiết bị của bạn và do bạn tự ghi nhận."*
