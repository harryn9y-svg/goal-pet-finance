# DATA MODEL & SCHEMA SPECIFICATION — GoalPet Finance

**Công nghệ lưu trữ:** SQLite cục bộ thông qua AndroidX Room (`goalpet_finance.db`)  
**Phiên bản Schema mục tiêu:** Room Version `2` (nâng cấp từ Version `1` lõi 5 bảng sang 7 bảng bổ sung `recurring_transactions` và `budgets`)  
**Kiểu tiền tệ:** Số nguyên `Long` (`INTEGER` trong SQLite, đơn vị nhỏ nhất của loại tiền hiện hành — VD: đồng VND, không dùng `REAL`/`Double`).

---

## 1. Entity-Relationship Diagram (ERD)

```mermaid
erDiagram
    wallets ||--o| goals : "1:1 dedicated Goal Wallet"
    wallets ||--o{ transactions : "walletId (INCOME/EXPENSE)"
    wallets ||--o{ transactions : "fromWalletId (TRANSFER)"
    wallets ||--o{ transactions : "toWalletId (TRANSFER)"
    wallets ||--o{ recurring_transactions : "walletId / fromWalletId / toWalletId"
    goals ||--o{ pet_milestones : "1:N immutable milestones"
    categories ||--o{ budgets : "groupName reference (logical)"

    wallets {
        TEXT id PK
        TEXT name
        TEXT type "MAIN|SPENDING|SAVINGS|INVESTMENT|CUSTOM|GOAL"
        INTEGER balance "Long >= 0"
        TEXT icon
        INTEGER isArchived "Boolean 0/1"
        INTEGER createdAt "Epoch millis"
    }

    goals {
        TEXT id PK
        TEXT name
        TEXT description
        TEXT reason
        TEXT icon
        INTEGER targetAmount "Long > 0"
        INTEGER deadlineEpochDay "Nullable LocalDate epochDay"
        INTEGER startEpochDay "LocalDate epochDay"
        TEXT status "ACTIVE|PAUSED|COMPLETED|ARCHIVED"
        TEXT walletId FK,UK "1:1 -> wallets.id (RESTRICT)"
        TEXT petSpecies "MOCHI|KITSUNE|POKO"
        TEXT petName
        INTEGER highestStageUnlocked "0..4 monotonic"
        INTEGER createdAt "Epoch millis"
        INTEGER completedAt "Nullable epoch millis"
    }

    transactions {
        TEXT id PK
        TEXT type "INCOME|EXPENSE|TRANSFER"
        INTEGER amount "Long > 0"
        TEXT walletId "Nullable (INCOME/EXPENSE)"
        TEXT fromWalletId "Nullable (TRANSFER)"
        TEXT toWalletId "Nullable (TRANSFER)"
        TEXT categoryGroup
        TEXT categoryDetail
        INTEGER isPlanned "Boolean 0/1 (EXPENSE)"
        TEXT note
        INTEGER timestamp "Epoch millis"
    }

    categories {
        TEXT id PK
        TEXT groupName
        TEXT detailName
        INTEGER isIncome "Boolean 0/1"
        INTEGER isHidden "Boolean 0/1"
        INTEGER sortOrder
    }

    pet_milestones {
        TEXT id PK
        TEXT goalId FK "-> goals.id (RESTRICT)"
        TEXT code "CREATED|PCT_25|PCT_50|PCT_75|COMPLETED|POST_COMPLETE_WITHDRAW"
        TEXT label
        INTEGER achievedAt "Epoch millis"
    }

    recurring_transactions {
        TEXT id PK
        TEXT type "INCOME|EXPENSE|TRANSFER"
        INTEGER amount "Long > 0"
        TEXT walletId "Nullable (INCOME/EXPENSE)"
        TEXT fromWalletId "Nullable (TRANSFER)"
        TEXT toWalletId "Nullable (TRANSFER)"
        TEXT categoryGroup
        TEXT categoryDetail
        TEXT note
        INTEGER dayOfMonth "1..28"
        INTEGER isActive "Boolean 0/1"
        INTEGER lastExecutedEpochDay "Nullable LocalDate epochDay"
        INTEGER createdAt "Epoch millis"
    }

    budgets {
        TEXT id PK
        TEXT categoryGroup UK "Unique"
        INTEGER monthlyLimit "Long > 0"
        INTEGER isActive "Boolean 0/1"
        INTEGER createdAt "Epoch millis"
    }
```

---

## 2. Đặc tả chi tiết từng bảng (Table & Column Specifications)

### 2.1. Bảng `wallets` (`WalletEntity`)
Lưu trữ tất cả các ví trong hệ thống, bao gồm 4 ví mặc định, ví tùy chỉnh và các Goal Wallets.

| Cột | Kiểu Kotlin | Kiểu SQLite | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `String` | `TEXT` | `PRIMARY KEY` | Mã định danh (`wallet_main`, `wallet_spending`, `wallet_savings`, `wallet_investment`, `w_<uuid>`, `gw_<uuid>`). |
| `name` | `String` | `TEXT` | `NOT NULL` | Tên hiển thị của ví. |
| `type` | `WalletType` | `TEXT` | `NOT NULL` | Enum: `MAIN`, `SPENDING`, `SAVINGS`, `INVESTMENT`, `CUSTOM`, `GOAL`. |
| `balance` | `Long` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | Số dư hiện tại (số nguyên `>= 0`). Là Single Source of Truth cho cả ví thường lẫn Goal Wallet. |
| `icon` | `String` | `TEXT` | `NOT NULL`, `DEFAULT '👛'` | Emoji biểu tượng ví. |
| `isArchived` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | Đánh dấu ví đã lưu trữ (`0` = hoạt động, `1` = đã lưu trữ). |
| `createdAt` | `Long` | `INTEGER` | `NOT NULL` | Thời điểm tạo (UTC epoch milliseconds). |

### 2.2. Bảng `goals` (`GoalEntity`)
Lưu trữ thông tin mục tiêu tiết kiệm và Virtual Pet đồng hành. Không lưu số dư trực tiếp.

| Cột | Kiểu Kotlin | Kiểu SQLite | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `String` | `TEXT` | `PRIMARY KEY` | Mã mục tiêu (`goal_<uuid>`). |
| `name` | `String` | `TEXT` | `NOT NULL` | Tên mục tiêu (VD: *"Mua MacBook Pro"*). |
| `description` | `String` | `TEXT` | `NOT NULL`, `DEFAULT ''` | Mô tả chi tiết (tùy chọn). |
| `reason` | `String` | `TEXT` | `NOT NULL`, `DEFAULT ''` | Lý do mục tiêu quan trọng (*"Vì sao mục tiêu này có ý nghĩa?"*). |
| `icon` | `String` | `TEXT` | `NOT NULL`, `DEFAULT '🎯'` | Emoji đại diện mục tiêu. |
| `targetAmount` | `Long` | `INTEGER` | `NOT NULL` | Số tiền mục tiêu (`> 0`). |
| `deadlineEpochDay` | `Long?` | `INTEGER` | `NULLABLE` | Ngày đích dự kiến (`LocalDate.toEpochDay()`). `NULL` nếu không đặt hạn. |
| `startEpochDay` | `Long` | `INTEGER` | `NOT NULL` | Ngày bắt đầu (`LocalDate.toEpochDay()`). |
| `status` | `GoalStatus` | `TEXT` | `NOT NULL`, `DEFAULT 'ACTIVE'` | Enum: `ACTIVE`, `PAUSED`, `COMPLETED`, `ARCHIVED`. |
| `walletId` | `String` | `TEXT` | `NOT NULL`, `UNIQUE`, `FK -> wallets(id) ON DELETE RESTRICT` | Khóa ngoại 1-1 trỏ đến Goal Wallet riêng biệt. |
| `petSpecies` | `PetSpecies` | `TEXT` | `NOT NULL`, `DEFAULT 'MOCHI'` | Loài Virtual Pet: `MOCHI`, `KITSUNE`, `POKO`. |
| `petName` | `String` | `TEXT` | `NOT NULL`, `DEFAULT 'Mochi'` | Tên Pet do người dùng đặt. |
| `highestStageUnlocked` | `Int` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | Cấp độ cao nhất từng mở khóa (`0..4`). Chỉ tăng, không bao giờ giảm. |
| `createdAt` | `Long` | `INTEGER` | `NOT NULL` | Thời điểm tạo (epoch millis). |
| `completedAt` | `Long?` | `INTEGER` | `NULLABLE` | Thời điểm chạm mốc 100% lần đầu (epoch millis). |

- **Index:** `UNIQUE INDEX index_goals_walletId ON goals(walletId)`.
- **Projection (`GoalWithBalance`):** Truy vấn `INNER JOIN wallets w ON g.walletId = w.id` để trả về `currentBalance = w.balance`, kèm các thuộc tính tính toán `remainingAmount`, `displayProgressPercent` (cap `0..100`), và `isOverTarget`.

### 2.3. Bảng `transactions` (`TransactionEntity`)
Sổ cái giao dịch toàn hệ thống (Income, Expense, Transfer).

| Cột | Kiểu Kotlin | Kiểu SQLite | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `String` | `TEXT` | `PRIMARY KEY` | Mã giao dịch (`tx_<uuid>`). |
| `type` | `TransactionType` | `TEXT` | `NOT NULL` | Enum: `INCOME`, `EXPENSE`, `TRANSFER`. |
| `amount` | `Long` | `INTEGER` | `NOT NULL` | Số tiền giao dịch (`> 0`). |
| `walletId` | `String?` | `TEXT` | `NULLABLE` | Ví tác động cho `INCOME` (luôn là `wallet_main`) và `EXPENSE` (mặc định `wallet_spending`). |
| `fromWalletId` | `String?` | `TEXT` | `NULLABLE` | Ví nguồn cho `TRANSFER` (`NULL` với Income/Expense). |
| `toWalletId` | `String?` | `TEXT` | `NULLABLE` | Ví đích cho `TRANSFER` (`NULL` với Income/Expense). |
| `categoryGroup` | `String` | `TEXT` | `NOT NULL`, `DEFAULT ''` | Nhóm danh mục cấp 1 (VD: `Ăn uống`, `Thu nhập`). |
| `categoryDetail` | `String` | `TEXT` | `NOT NULL`, `DEFAULT ''` | Danh mục chi tiết cấp 2 (VD: `Ăn sáng`, `Lương`). |
| `isPlanned` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 1` | Thuộc tính cho `EXPENSE`: `1` = Planned, `0` = Unexpected. |
| `note` | `String` | `TEXT` | `NOT NULL`, `DEFAULT ''` | Ghi chú giao dịch. |
| `timestamp` | `Long` | `INTEGER` | `NOT NULL` | Thời điểm phát sinh giao dịch (epoch millis). |

- **Indices:**
  - `index_transactions_timestamp ON transactions(timestamp)` — tối ưu sắp xếp lịch sử & lọc theo tháng.
  - `index_transactions_walletId ON transactions(walletId)` — tối ưu lịch sử theo ví (Income/Expense).
  - `index_transactions_fromWalletId ON transactions(fromWalletId)` — tối ưu truy vấn chiều chuyển đi.
  - `index_transactions_toWalletId ON transactions(toWalletId)` — tối ưu truy vấn chiều chuyển đến.

### 2.4. Bảng `categories` (`CategoryEntity`)
Danh mục thu/chi 2 cấp (`groupName → detailName`), hỗ trợ ẩn danh mục thay vì xóa để bảo toàn lịch sử.

| Cột | Kiểu Kotlin | Kiểu SQLite | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `String` | `TEXT` | `PRIMARY KEY` | Mã danh mục (`cat_exp_<n>`, `cat_inc_<n>`, `cat_custom_<uuid>`). |
| `groupName` | `String` | `TEXT` | `NOT NULL` | Tên nhóm cấp 1 (VD: `Ăn uống`, `Di chuyển`, `Nhà ở`, `Thu nhập`). |
| `detailName` | `String` | `TEXT` | `NOT NULL` | Tên chi tiết cấp 2 (VD: `Ăn sáng`, `Xăng`, `Lương`). |
| `isIncome` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | `0` = Danh mục Chi tiêu, `1` = Danh mục Thu nhập. |
| `isHidden` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | `1` = Ẩn khỏi danh sách chọn mới (vẫn hiển thị ở giao dịch cũ). |
| `sortOrder` | `Int` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | Thứ tự hiển thị ưu tiên. |

### 2.5. Bảng `pet_milestones` (`PetMilestoneEntity`)
Nhật ký thành tựu bất biến (append-only) của Virtual Pet gắn với từng Goal.

| Cột | Kiểu Kotlin | Kiểu SQLite | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `String` | `TEXT` | `PRIMARY KEY` | Mã sự kiện (`ms_<uuid>`). |
| `goalId` | `String` | `TEXT` | `NOT NULL`, `FK -> goals(id) ON DELETE RESTRICT` | Mục tiêu sở hữu mốc thành tựu. |
| `code` | `String` | `TEXT` | `NOT NULL` | Mã sự kiện: `CREATED`, `PCT_25`, `PCT_50`, `PCT_75`, `COMPLETED`, `POST_COMPLETE_WITHDRAW`. |
| `label` | `String` | `TEXT` | `NOT NULL` | Mô tả hiển thị cho người dùng. |
| `achievedAt` | `Long` | `INTEGER` | `NOT NULL` | Thời điểm đạt mốc (epoch millis). |

- **Index:** `index_pet_milestones_goalId ON pet_milestones(goalId)`.

### 2.6. Bảng `recurring_transactions` (`RecurringTransactionEntity` — Room v2)
Lưu lịch giao dịch định kỳ hàng tháng (tiền thuê nhà, lương hàng tháng, trích tiết kiệm định kỳ vào Goal).

| Cột | Kiểu Kotlin | Kiểu SQLite | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `String` | `TEXT` | `PRIMARY KEY` | Mã lịch định kỳ (`rec_<uuid>`). |
| `type` | `TransactionType` | `TEXT` | `NOT NULL` | `INCOME`, `EXPENSE`, hoặc `TRANSFER`. |
| `amount` | `Long` | `INTEGER` | `NOT NULL` | Số tiền dự kiến (`> 0`). |
| `walletId` | `String?` | `TEXT` | `NULLABLE` | Ví áp dụng cho `INCOME`/`EXPENSE`. |
| `fromWalletId` | `String?` | `TEXT` | `NULLABLE` | Ví nguồn cho `TRANSFER`. |
| `toWalletId` | `String?` | `TEXT` | `NULLABLE` | Ví đích cho `TRANSFER`. |
| `categoryGroup` | `String` | `TEXT` | `NOT NULL`, `DEFAULT ''` | Nhóm danh mục. |
| `categoryDetail` | `String` | `TEXT` | `NOT NULL`, `DEFAULT ''` | Chi tiết danh mục. |
| `note` | `String` | `TEXT` | `NOT NULL`, `DEFAULT ''` | Ghi chú mặc định khi sinh giao dịch. |
| `dayOfMonth` | `Int` | `INTEGER` | `NOT NULL`, `DEFAULT 1` | Ngày đến hạn hàng tháng (`1..28`, an toàn cho cả tháng 2). |
| `isActive` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 1` | `1` = Đang hoạt động, `0` = Tạm dừng. |
| `lastExecutedEpochDay` | `Long?` | `INTEGER` | `NULLABLE` | Ngày thực thi gần nhất (`LocalDate.toEpochDay()`), tránh ghi trùng trong cùng tháng. |
| `createdAt` | `Long` | `INTEGER` | `NOT NULL` | Thời điểm tạo (epoch millis). |

### 2.7. Bảng `budgets` (`BudgetEntity` — Room v2)
Lưu hạn mức chi tiêu theo tháng cho từng nhóm danh mục để phục vụ Nhận thức tài chính chủ động.

| Cột | Kiểu Kotlin | Kiểu SQLite | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `String` | `TEXT` | `PRIMARY KEY` | Mã ngân sách (`bdg_<uuid>`). |
| `categoryGroup` | `String` | `TEXT` | `NOT NULL`, `UNIQUE` | Tên nhóm danh mục chi tiêu (VD: `Ăn uống`, `Di chuyển`). Mỗi nhóm có tối đa 1 hạn mức tháng. |
| `monthlyLimit` | `Long` | `INTEGER` | `NOT NULL` | Hạn mức chi tiêu hàng tháng (`> 0`). |
| `isActive` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 1` | `1` = Đang theo dõi, `0` = Tạm tắt. |
| `createdAt` | `Long` | `INTEGER` | `NOT NULL` | Thời điểm tạo (epoch millis). |

- **Index:** `UNIQUE INDEX index_budgets_categoryGroup ON budgets(categoryGroup)`.

---

## 3. TypeConverters (Room)

Tất cả các Enum được lưu dưới dạng tên chuỗi (`name`) để dễ đọc khi debug SQLite và xuất/nhập JSON Backup:
- `WalletType` ↔ `String`
- `GoalStatus` ↔ `String`
- `TransactionType` ↔ `String`
- `PetSpecies` ↔ `String`

---

## 4. Bất biến dữ liệu (Data Invariants)

1. **Wallet Balance Invariant:** $\forall w \in \text{wallets},\; w.\text{balance} \ge 0$.
2. **Goal 1:1 Wallet Invariant:** Mỗi hàng trong `goals` trỏ đến đúng 1 hàng `wallets` có `type = 'GOAL'`, được cưỡng chế bởi `UNIQUE(walletId)` và `FOREIGN KEY ... ON DELETE RESTRICT`.
3. **Single Source of Truth Invariant:** Mọi màn hình đọc tiến độ Goal phải dùng `GoalWithBalance` (JOIN với `wallets.balance`).
4. **Hub-and-Spoke Transfer Invariant:** Với mọi hàng `transactions` có `type = 'TRANSFER'`, luôn thỏa mãn `fromWalletId IS NOT NULL`, `toWalletId IS NOT NULL`, `fromWalletId != toWalletId`, và `fromWalletId = 'wallet_main' OR toWalletId = 'wallet_main'`.
5. **No Goal Direct Expense Invariant:** Với mọi hàng `transactions` có `type = 'EXPENSE'`, `walletId` không bao giờ trỏ tới ví có `type = 'GOAL'`.
6. **Monotonic Pet Progress Invariant:** `goals.highestStageUnlocked` chỉ nằm trong `0..4` và không bao giờ giảm; bảng `pet_milestones` không có lệnh `DELETE` trong luồng nghiệp vụ thông thường.
7. **Accounting Reconciliation Invariant:**
   $$\sum_{w \in \text{wallets}} w.\text{balance} \equiv \sum_{t \in \text{INCOME}} t.\text{amount} - \sum_{t \in \text{EXPENSE}} t.\text{amount}$$
   (đảm bảo không rò rỉ hoặc nhân đôi tài sản qua các phép chuyển ví nội bộ).

---

## 5. Chiến lược Migration (Room v1 → v2)

Khi nâng cấp từ Room `version = 1` (5 bảng lõi) lên `version = 2` (7 bảng), `AppDatabase.MIGRATION_1_2` chạy tường minh (không dùng `fallbackToDestructiveMigration` để bảo toàn tuyệt đối dữ liệu tài chính người dùng):

```sql
CREATE TABLE IF NOT EXISTS `recurring_transactions` (
    `id` TEXT NOT NULL,
    `type` TEXT NOT NULL,
    `amount` INTEGER NOT NULL,
    `walletId` TEXT,
    `fromWalletId` TEXT,
    `toWalletId` TEXT,
    `categoryGroup` TEXT NOT NULL,
    `categoryDetail` TEXT NOT NULL,
    `note` TEXT NOT NULL,
    `dayOfMonth` INTEGER NOT NULL,
    `isActive` INTEGER NOT NULL,
    `lastExecutedEpochDay` INTEGER,
    `createdAt` INTEGER NOT NULL,
    PRIMARY KEY(`id`)
);

CREATE TABLE IF NOT EXISTS `budgets` (
    `id` TEXT NOT NULL,
    `categoryGroup` TEXT NOT NULL,
    `monthlyLimit` INTEGER NOT NULL,
    `isActive` INTEGER NOT NULL,
    `createdAt` INTEGER NOT NULL,
    PRIMARY KEY(`id`)
);

CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_categoryGroup`
    ON `budgets` (`categoryGroup`);
```
