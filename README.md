# GoalPet Finance

**Goal-first Personal Finance App** — *"Save for what matters – Tiết kiệm cho điều bạn thực sự mong muốn."*

Local-first Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Room SQLite** (zero bank/brokerage APIs, 100% on-device data).

## Key Features (`v1.2.1`)

- **Savings Goals & 1-to-1 Goal Wallets**: Create independent goals with dedicated Goal Wallets, automatic Savings Plans (daily/weekly/monthly), completion forecasts, and milestone history.
- **Hub-and-Spoke Wallet System**: `Main Wallet` coordinates all sub-wallets (`Spending`, `Savings`, `Investment`, `Custom`, and `Goal Wallets`). No negative balances, no double-counting Total Assets, and internal transfers are never misclassified as income or expense.
- **5-Stage Illustrated Virtual Hamster**: Every goal has its own non-punitive Hamster companion that evolves across 5 stages (`0%`, `25%`, `50%`, `75%`, `100%`) while preserving all unlocked milestones.
- **Fast Entry & Voice Batch Input**: Natural language quick entry (`ăn sáng 35k, cà phê 45k, xăng 80k`) with single-item or multi-item Voice Input review and batch save.
- **Home Screen Widgets**:
  - **Quick Voice Widget (`2×1` / `1×1`)**: 1-tap voice logging directly from the home screen.
  - **GoalPet Companion Widget (`4×2`)**: Live goal progress, illustrated Hamster evolution stage, PIN privacy masking, and quick actions.
- **Proactive Financial Awareness & Insights**: Unexpected expense impact analysis with recovery suggestions, category Donut chart, 3-month comparison, optional soft budgets, and recurring transactions.
- **Security, Themes & Backup**: Salted SHA-256 PIN lock, Biometric verification, 12-char Recovery Code, Local JSON Backup/Restore (SAF), EN/VI localization, multi-currency (`VND/USD/EUR/JPY`), Light/Dark mode, and 3 selectable visual themes.

## Documentation (`docs/`)

- [`INFORMATION_ARCHITECTURE.md`](docs/INFORMATION_ARCHITECTURE.md)
- [`USER_FLOWS.md`](docs/USER_FLOWS.md)
- [`SCREEN_SPECIFICATIONS.md`](docs/SCREEN_SPECIFICATIONS.md)
- [`BUSINESS_RULES.md`](docs/BUSINESS_RULES.md)
- [`DATA_MODEL.md`](docs/DATA_MODEL.md)
- [`TECHNICAL_DESIGN.md`](docs/TECHNICAL_DESIGN.md)
- [`MVP_ROADMAP.md`](docs/MVP_ROADMAP.md)
- [`OPEN_QUESTIONS.md`](docs/OPEN_QUESTIONS.md)

## Build & Verify

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```
