# Campus Wallet — Student Expense & Mess/Split Manager

A small Android app written in **Java** for college students who live in hostels or share a flat.
It keeps personal spending, the monthly mess bill and shared bills between friends in one place.

Built as a college mini project with a clean multi-module Gradle setup and real unit tests.

---

## Features

### 💸 Personal expenses
- Add, edit and delete expenses with title, amount, category, date and an optional note.
- Eight categories (Food, Mess, Travel, Stationery, Recharge, Rent, Fun, Other) with coloured badges.
- Month-by-month navigation, monthly total and a category breakdown with progress bars.
- Dashboard shows the latest expenses and how much is left of the monthly budget.

### 🍽 Mess manager
- Fixed monthly fee **and/or** a per-meal rate — whatever your mess follows.
- One-tap meal attendance for breakfast, lunch and dinner.
- Automatic bill: `monthly fee + meals × rate + extra charges − payments`.
- Extra charges (guest meals, fines) and payments are recorded per month.
- Balance due is highlighted, and the dashboard shows the pending amount.

### 🤝 Split manager
- Create groups (hostel floor, roommates, trip) and add members.
- Add a bill paid by one member and shared by any subset of the group.
- Split **equally** (paise remainders are distributed fairly and the total always matches)
  or enter **custom amounts** (validated to add up to the bill).
- Live net balances: who gets money back and who owes.
- "Settle up" suggests the smallest number of payments, and recording a settlement clears the balances.
- Remove members (blocked while they are part of existing bills) and delete groups safely.

### ⚙️ Settings
- Monthly budget, your name (used in the greeting) and default mess rates.
- One-tap **clear all data**.

---

## Screens

| Screen | What it does |
| --- | --- |
| Dashboard (`MainActivity`) | Gradient summary card with monthly spend + budget progress, mess and split cards, category breakdown, recent expenses |
| Expenses (`ExpensesActivity`) | Month switcher, list with edit/delete, floating add button |
| Mess (`MessActivity`) | Bill breakdown, today's meal checkboxes, extra charges, payments, mess settings |
| Groups (`SplitActivity`) | All split groups with member count and total |
| Group detail (`GroupDetailActivity`) | Member balances, bills, settle-up dialog, add member/bill |
| Settings (`SettingsActivity`) | Budget, name, mess rates, clear data |

---

## Tech stack

- **Java 17**, Android SDK 34, minimum Android 8.0 (API 26)
- AndroidX + **Material 3** components (MaterialToolbar, Cards, TextInputLayout, MaterialDatePicker, FAB)
- SQLite via `SQLiteOpenHelper` (no external database library)
- Gradle 8.7 + Android Gradle Plugin 8.4.2
- JUnit 4 for logic tests, **Robolectric** for database and screen tests

---

## Project structure

```
java_proj/
├── core/                             # Pure Java domain module (no Android imports)
│   └── src/main/java/com/krishna/miniproj/core/
│       ├── Money.java                # Paise-based money parsing/formatting
│       ├── Budget.java
│       ├── Expense.java, Category.java, ExpenseSummary.java
│       ├── mess/                     # MealEntry, MessSettings, MessBill, MessCalculator
│       └── split/                    # SharedExpense, SplitEngine, SettlementCalculator
├── app/                              # Android application module
│   └── src/main/java/com/krishna/miniproj/
│       ├── data/                     # DbHelper, repositories, AppPrefs
│       └── ui/                       # Activities, adapters, dialogs, UiUtils
└── tools/fetch-robolectric-deps.ps1  # One-time test dependency download
```

### Why a separate `core` module?
All money maths lives in plain Java with no Android dependencies, so it can be tested in milliseconds:

- **No floating point money.** Every amount is a `long` number of paise. `Money` parses and formats `₹1,234.50`.
- **Splits always balance.** `SplitEngine.equalSplit` distributes leftover paise deterministically, so
  `sum(shares) == bill` for every bill.
- **Settle-up is minimal.** `SettlementCalculator` matches the largest debtor with the largest creditor,
  producing at most `members − 1` payments.
- **Mess bills are reproducible.** `MessCalculator` counts only the meals in the selected month.

### Database schema

| Table | Purpose |
| --- | --- |
| `expenses` | Personal expenses |
| `meals` | One row per meal eaten (`UNIQUE(meal_date, meal_type)`) |
| `mess_months` | Extra charges and payments per `YYYY-MM` |
| `groups`, `members` | Split groups and their members |
| `split_expenses`, `split_shares` | Bills and the stored share of every participant |
| `settlements` | Recorded "who paid whom" payments |

All dates are stored as ISO strings (`2026-02-14`) so they sort correctly in SQLite,
and foreign keys are enabled for cascade deletes.

---

## Build and run

Requirements: JDK 17 and the Android SDK (Platform 34 + Build Tools 34.0.0).
Point Gradle at your SDK with `local.properties`:

```properties
sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
```

Then:

```bash
# Windows
gradlew.bat :app:assembleDebug

# macOS / Linux
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
Install it with `adb install -r app/build/outputs/apk/debug/app-debug.apk`.

Or open the project in Android Studio (File → Open) and press Run.

---

## Tests

```bash
gradlew.bat :core:test :app:testDebugUnitTest
```

| Module | Tests | Coverage |
| --- | --- | --- |
| `core` | 40 | Money parsing/formatting, budget maths, expense summaries, equal/custom splits, balance maths, settle-up (including a randomised 200-round group test), mess bills, meal counting |
| `app` | 33 | SQLite repositories (CRUD, cascades, shared bills, settlements, month filters, mess accumulation), Robolectric smoke tests for every screen and a full tap-through test of the split-manager flow (create group, add members, add bill, settle up) |

**Robolectric on a locked-down network.** Robolectric downloads an `android-all` runtime the first
time it runs. If that download is blocked, fetch it once and keep it outside the repo:

```powershell
powershell -ExecutionPolicy Bypass -File tools/fetch-robolectric-deps.ps1
```

```bash
# macOS / Linux equivalent
curl -L -o ~/.robolectric-deps/android-all-instrumented-14-robolectric-10818077-i6.jar \
  https://repo1.maven.org/maven2/org/robolectric/android-all-instrumented/14-robolectric-10818077-i6/android-all-instrumented-14-robolectric-10818077-i6.jar
```

`app/build.gradle` already sets `robolectric.offline=true` and points at `~/.robolectric-deps`,
so tests run without network access after that.

---

## Design notes

- **Currency:** Indian rupees, stored and calculated in paise to avoid rounding bugs.
- **Month scope:** expenses, mess bills and settlements are all month-aware; the dashboard is
  pinned to the current month while the expenses and mess screens can browse any month.
- **Single user:** the app tracks *your* spending; split groups track everybody's shares.
- **Safe deletes:** group deletion removes bills, shares and settlements in one transaction;
  members who appear in bills cannot be removed accidentally.
- **Material 3 theming:** indigo → violet gradient hero card, 18–26 dp rounded surfaces,
  soft icon badges and consistent 16 dp screen padding.

---

## Possible extensions

- Export a month to CSV/PDF for the mess secretary.
- Recurring expenses and reminders.
- Cloud sync for groups (Firebase).
- Graphs for month-over-month spending.
- Dark theme.

---

## Author

**Krishna Arora**
Java mini project — Android app for student expense, mess and bill splitting.
