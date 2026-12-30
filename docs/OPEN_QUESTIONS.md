# PRODUCT DECISIONS & OPEN QUESTIONS — GoalPet Finance

Tài liệu ghi nhận toàn bộ các quyết định sản phẩm & kỹ thuật đã được thống nhất (kèm lý do) và danh sách các câu hỏi mở cần cân nhắc cho các giai đoạn mở rộng tiếp theo.

---

## 1. Quyết định đã chốt (Decision Log)

| ID | Chủ đề | Quyết định đã chốt | Lý do (Rationale) |
| :--- | :--- | :--- | :--- |
| **DEC-01** | **Định vị màn hình Home** | Tab 1 mặc định là **Goals (Mục tiêu & Pet)** thay vì Dashboard chi tiêu. | Khẳng định định vị *Goal-first*: mở app là thấy điều mình đang phấn đấu và người bạn đồng hành, giảm cảm giác áp lực khi nhìn vào danh sách chi tiêu. |
| **DEC-02** | **Mô hình dữ liệu Local-first** | 100% lưu trữ cục bộ bằng Room SQLite trên thiết bị; không yêu cầu đăng nhập tài khoản, không liên kết ngân hàng. | Bảo vệ tuyệt đối quyền riêng tư tài chính, chạy mượt khi offline, loại bỏ chi phí vận hành server & rủi ro bảo mật ngân hàng. |
| **DEC-03** | **Mô hình ví Hub-and-Spoke** | Mọi `INCOME` vào `Main Wallet`; mọi `TRANSFER` bắt buộc 1 đầu là `Main Wallet` (cấm chuyển trực tiếp giữa 2 ví nhánh). | Tạo dòng tiền minh bạch, dễ đối soát và dễ giải thích cho người dùng phổ thông; tránh mạng lưới chuyển chéo rối rắm giữa nhiều ví nhỏ. |
| **DEC-04** | **Single Source of Truth cho Goal** | Mỗi `Goal` liên kết 1-1 với 1 `Goal Wallet` (`UNIQUE walletId`). Không lưu cột `savedAmount` riêng trên bảng `goals`. | Loại bỏ hoàn toàn lỗi lệch số liệu giữa ví và mục tiêu; mọi truy vấn qua `GoalWithBalance` luôn khớp 100% với sổ cái. |
| **DEC-05** | **Không cộng trùng Tổng tài sản** | `Total Recorded Assets = SUM(wallets.balance)` (đã bao gồm `Goal Wallets`). | Đảm bảo nguyên tắc kế toán cơ bản: chuyển tiền vào Goal chỉ là phân bổ lại tài sản, không làm tăng giả tổng tài sản. |
| **DEC-06** | **Giới hạn hiển thị 100% & Over-target** | Thanh tiến độ cap ở `100%`, `remainingAmount = 0`, nhưng vẫn giữ và hiển thị chính xác số dư thực tế khi `balance > target`. | Giao diện thanh tiến độ gọn gàng, không bị tràn layout, đồng thời trung thực tuyệt đối với số tiền thật người dùng đã tiết kiệm. |
| **DEC-07** | **Virtual Pet không trừng phạt** | Rút tiền từ Goal **không** làm Pet chết, giảm cấp hay mất milestone; `highestStageUnlocked` chỉ tăng không giảm. | Tài chính cá nhân luôn có tình huống bất ngờ. Cơ chế trừng phạt gây tâm lý tội lỗi khiến người dùng bỏ app; cơ chế đồng hành giữ động lực dài hạn. |
| **DEC-08** | **Đồ họa Pet bằng Compose Canvas** | Vẽ 3 loài Pet (`MOCHI`, `KITSUNE`, `POKO`) × 5 giai đoạn thuần bằng Jetpack Compose `Canvas`. | Dung lượng APK siêu nhẹ, sắc nét ở mọi mật độ màn hình, dễ tùy biến màu sắc/animation và không phụ thuộc bản quyền asset bên ngoài. |
| **DEC-09** | **Toán học số nguyên (`Long`)** | Lưu toàn bộ số tiền bằng `Long` (đơn vị nhỏ nhất), cấm `Float`/`Double` trong sổ cái. | Loại bỏ hoàn toàn sai số làm tròn dấu phẩy động (IEEE 754) khi cộng/trừ hàng nghìn giao dịch. |
| **DEC-10** | **Quick NLP luôn Preview & Confirm** | Bộ phân tích ngôn ngữ tự nhiên tiếng Việt (`parseQuickTransaction`) chỉ điền trước biểu mẫu; chuỗi mơ hồ gắn cờ `isUncertain`. | Giữ tốc độ nhập liệu nhanh (< 5 giây) nhưng không bao giờ ghi sai sổ cái do đoán ngầm. |
| **DEC-11** | **Negative-Balance Guard khi Edit/Delete** | Chỉ cho phép sửa/xóa giao dịch nếu số dư sau hoàn tác của tất cả các ví liên quan vẫn `>= 0`. | Duy trì bất biến không âm số dư trên toàn bộ sổ cái và tránh làm hỏng lịch sử phân bổ dòng tiền. |
| **DEC-12** | **Backup/Restore qua SAF JSON** | Dùng Storage Access Framework (SAF) xuất/nhập file `.json` có `schemaVersion`, khôi phục nguyên tử trong `withTransaction`. | Không cần quyền đọc/ghi bộ nhớ rộng trên Android mới, người dùng chủ động lưu bản sao ở nơi họ tin tưởng (máy hoặc Drive cá nhân). |
| **DEC-13** | **Bảo mật cục bộ + Recovery Code** | PIN 4 số lưu Salted SHA-256 + `BiometricPrompt` + Recovery Code 1 lần (lưu hash) cho kịch bản quên PIN offline. | Giải quyết bài toán quên PIN trong ứng dụng 100% offline mà không cần thu thập email hay số điện thoại. |
| **DEC-14** | **Chi tiêu `Unexpected` độc lập với Goal** | `isPlanned = false` không tự động trừ tiền từ Goal Wallet và dùng màu Warm Amber trung tính. | Tôn trọng quyền quyết định của người dùng đối với quỹ mục tiêu và giữ thái độ trung tính, không phán xét. |

---

## 2. Câu hỏi mở cho các giai đoạn tiếp theo (Future-Phase Open Questions)

### OQ-01: Hỗ trợ số thập phân cho các đồng tiền có xu (USD / EUR)?
- **Bối cảnh:** Hiện tại hệ thống lưu `Long` theo đơn vị nguyên (phù hợp tuyệt đối với `VND` và `JPY`). Với `USD`/`EUR`, người dùng đang nhập số nguyên USD/EUR (VD: `$1,250`).
- **Câu hỏi:** Ở Phase 3 khi mở rộng mạnh thị trường quốc tế, có nên chuyển sang lưu theo minor unit (cents, nhân 100) cho USD/EUR kèm cột `currencyCode` trên từng giao dịch, hay giữ mô hình đơn giản 1 đơn vị tiền tệ toàn app?
- **Đề xuất tạm thời:** Giữ 1 đơn vị tiền tệ toàn app ở MVP & Phase 2; nếu mở rộng quốc tế ở Phase 3, thêm `currencyDecimalScale` vào metadata backup và migrate có kiểm soát.

### OQ-02: Nhắc nhở chủ động qua Local Notification (WorkManager)?
- **Bối cảnh:** Phase 2 đã có `recurring_transactions` và `budgets` kiểm tra khi người dùng mở app.
- **Câu hỏi:** Có nên bổ sung Local Notification định kỳ (qua `WorkManager`, tắt mặc định hoặc opt-in trong Settings) để nhắc khoản định kỳ đến hạn và nhắc nhịp nạp Goal hàng tuần?
- **Đề xuất tạm thời:** Opt-in hoàn toàn (người dùng tự bật và chọn khung giờ nhắc), đảm bảo nội dung thông báo nhẹ nhàng, không spam và không hiển thị số tiền nhạy cảm trên màn hình khóa.

### OQ-03: Đồng bộ Cloud mã hóa đầu cuối (End-to-End Encrypted Cloud Sync)?
- **Bối cảnh:** Hiện tại người dùng chuyển máy bằng cách xuất/nhập file JSON qua SAF.
- **Câu hỏi:** Trong tương lai có cần tích hợp tùy chọn sao lưu tự động lên Google Drive cá nhân (AppData folder) có mã hóa bằng mật khẩu/Recovery Code của người dùng không?
- **Đề xuất tạm thời:** Giữ 100% Local-first là chế độ mặc định; nếu triển khai ở Phase 3, chỉ làm dưới dạng tùy chọn mở rộng (opt-in) và vẫn hoạt động đầy đủ khi tắt mạng.

### OQ-04: Home Screen Widget (Jetpack Glance)?
- **Bối cảnh:** Người dùng muốn thấy tiến độ Goal chính + hình ảnh Virtual Pet ngay trên màn hình chính Android, hoặc bấm nút `+` ghi nhanh giao dịch mà không cần mở toàn bộ app.
- **Câu hỏi:** Ưu tiên Widget hiển thị **1 Goal nổi bật + Pet** hay **Quick Add Expense** trước? (Cần cân nhắc ẩn số dư khi app đang bật khóa PIN).
- **Đề xuất tạm thời:** Ưu tiên Widget hiển thị tiến độ % + Pet (có tùy chọn ẩn số tiền tuyệt đối để bảo vệ quyền riêng tư).

### OQ-05: Mở rộng bộ sưu tập Virtual Pet & Quỹ chung (Shared Goals)?
- **Bối cảnh:** Hiện có 3 loài Pet (`MOCHI`, `KITSUNE`, `POKO`) phục vụ cá nhân.
- **Câu hỏi:** Có nên mở khóa thêm loài Pet mới khi người dùng hoàn thành Goal đầu tiên (thưởng nội tại, không paywall), hoặc thêm tùy chọn phụ kiện kỷ niệm theo mùa?
- **Đề xuất tạm thời:** Mở rộng thêm loài Pet mới như phần thưởng hoàn thành mục tiêu, giữ vững triết lý không áp lực và không thương mại hóa gây phiền nhiễu.

### OQ-06: Xuất báo cáo CSV / PDF cho đối soát cá nhân?
- **Bối cảnh:** JSON Backup phục vụ khôi phục dữ liệu app, chưa tối ưu để người dùng mở xem bằng Excel/Google Sheets.
- **Câu hỏi:** Có cần bổ sung nút **"Xuất CSV theo khoảng thời gian"** trong tab Transactions / Settings ở Phase 2.5 không?
- **Đề xuất tạm thời:** Có — triển khai nhẹ bằng SAF (`text/csv`, UTF-8 BOM để Excel hiển thị đúng tiếng Việt), không cần thư viện ngoài.
