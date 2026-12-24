## 1. App Shell, Navigation & Entry States

- **Main Navigation (4 primary tabs)**:
  1. **Home** (Dashboard)
  2. **Customers** (Accounts / Ledgers & Credit Cards)
  3. **Goals** (Reserves, Savings, Piggy Banks & EMI Plans)
  4. **Settings** (Appearance, Preferences, Maintenance, Recovery)
  - Plus a **Global Quick Entry button** (accessible on Home and the Customers list) that opens the fast transaction entry sheet.
  - Sub-views reachable from the shell/tabs: **Analytics**, **Reminders**, and **Standalone Public Payment Stash page** (?pay= / ?stash= URL route).
  - Tab keep-alive (visited tabs stay mounted for instant switching) and a back-navigation stack so Back closes the topmost modal/sheet/picker before leaving a tab or screen.
- **Splash / Loading Skeleton**: AppShellSkeleton & DashboardSkeleton.
- **Login / Auth Screen**:
  - Google Sign-In (web popup/redirect + native Credential Manager on Android).
  - **Offline Guest Mode** (local-guest-session) — full app works locally in localStorage with zero Firebase keys required.
  - Animated rotating onboarding phrases.
- **Biometric Lock Screen**: Full-screen lock overlay gating the app on launch/resume when enabled (Android BiometricPrompt / WebAuthn credential with cached user hint).
- **Offline Status Notification**: Single toast after login/unlock if the browser is offline confirming writes queue locally and sync on reconnect.
- **Standalone Public Payment Stash Page**: Public read-only page reached via ?pay=\<uid> or ?stash=\<uid> (or decoded inline QR payload fallback) showing owner name, photo, MFS accounts, and Bank accounts with one-tap copy—no edit/drag controls.

---

## 2. Primary Screens & Panels

### A. Home / Dashboard (Dashboard.tsx)

- **Greeting & Weather Header**:
  - Personalized greeting + owner display name.
  - Clickable live weather chip (temperature, condition icon, location) that opens the **Weather & Location Modal**.
- **Toggleable Upcoming Reminders Strip**: Shows active upcoming customer & EMI reminders right inside the header (can be turned off in Settings).
- **Daily Telemetry & Action Bar**:
  - Date switcher for viewing any day's activity, with quick action buttons (Quick Entry, Reminders, Analytics, Payment Stash / QR).
- **KPI Cards (3 cards)**:
  - **Collected Today** (payments received + hairline progress meter).
  - **Dues Issued Today** (new dues added).
  - **Collection Efficiency** (radial arc gauge).
- **Tag Intelligence Pie/Donut Chart** (TagDistributionChart.tsx, toggleable in Settings):
  - Switches between **Due** and **Payment** breakdowns.
  - Interactive slice selection over a rolling 1-month window of tagged entries.
- **Priority Receivables List**: Top overdue/highest-balance accounts with quick jump into their ledger.
- **Daily Entries Feed**: Filtered transaction list for the selected day with entry counts.

### B. Analytics View (AnalyticsManager.tsx)

- **Month Filter & Monthly KPI Snap Carousel** (total dues, payments, net, count).
- **6-Month Fluid Trend / Histogram Chart**:
  - Toggle between **Trend (dual smooth SVG area/spline curves with interactive crosshair & hover nodes)** and **Bars (recessed tracks with dual Due/Payment pillars)**.
  - Shared floating summary bar for the active/selected month.
- **Proportional Cash vs. Credit Split Bar**.
- **Leaderboards**: Top paying/owing customers with proportional horizontal bars.

### C. Customers & Credit Cards (CustomerManager.tsx)

#### List View

- **Search Bar**: Supports English **and phonetic Bangla-in-English** fuzzy matching.
- **Status Filter Control**: All / Due / Settled / Overpaid.
- **Sort Menu (floating dropdown)**: Recent / High Balance / Low Balance / Custom (manual order).
- **Account Row / Swipeable Card**:
  - Avatar photo (or initials fallback), pinned indicator, Credit Card badge + billing day if applicable, outstanding balance.
  - **Swipe actions** (toggleable in Settings): quick delete / actions; **long-press** opens Pin Action modal.
  - Quick buttons: **WhatsApp**, **Call**, **Open Ledger**.
- **Inline Add Account Form**:
  - Account Type switcher: Standard vs. Credit Card.
  - Contact Photo Picker (triggers **Contact Photo Crop Modal**).
  - Name, Phone (with BD operator logo auto-detection + **Contact Number Picker Modal**).
  - Credit Card-only fields: **Billing Day (1–31)** and **Linked Bank SMS Sender** picker.

#### Customer / Card Detail & Ledger View

- **Header Actions**: Edit Info, Pin/Unpin, Generate **Receipt PNG** (standard accounts) or **Statement PDF** (credit cards), Manage Statements / Archive, Link Bank SMS (credit cards).
- **Inline Edit Mode**: Photo crop/remove, Account Type switch, Name, Phone (with contact picker), Billing Day, Linked SMS Sender.
- **Expandable Balance Totals Panel**: Shows lifetime **Total Billed** and **Total Paid** alongside current outstanding balance.
- **Credit Card Billing Cycle Dashboard** (for credit_card accounts only):
  - Two cycle cards (**Current Unbilled** vs. **Last Billed Statement**).
  - Settlement status, billing cycle rule notice, spend comparison vs. previous cycle, and **1-Tap Quick Settle** button.
- **Reminder Message Composer**:
  - 3 selectable reminder message templates (1 / 2 / 3).
  - Toggle checkboxes to append your **MFS details** and/or **Bank details** from your Payment Stash.
  - Live message preview + send via **SMS** or **WhatsApp**.
- **Integrated Ledger Tag Filter Strip**: Horizontally scrollable filter chips scoped to the account's tags.
- **Paginated Transaction List** (starts at 5, loads +10 per click):
  - Grouped by date or tag.
  - Shows amount, tag icon/logo/color, description, timestamp, **Edited** indicator (opens **Audit History Log**).
  - Per-row actions: **Snapshot (point-in-time balance)**, **Edit**, **Delete**.
- **Archived Statements Section**: Displays archived/merged older statement entries stored on the account profile.

### D. Reserves / Goals & EMI (GoalsManager.tsx)

- **Tab Filter**: Active vs. History (completed / cancelled).
- **Goal Cards** with circular progress ring, saved vs. target, frequency, status, and type (Savings / Deposit / Open-Ended Piggy Bank).
- **EMI & Loan Support**: Tracks principal, interest rate, calculated interest amount, tenure (months), installment amount, and linked customer.
- **Goal Detail Modal**:
  - Financial progress & overview.
  - Linked customer & editable notes.
  - Collapsible EMI & Loan Details breakdown.
  - **Deposit / Withdrawal Form** (add contribution with amount, date, note).
  - Full contribution history with per-entry **Edit** and **Delete**.
  - Actions: Rename, Set/Edit **Monthly EMI Reminder**, Mark Completed, Cancel, Reactivate, Delete Permanently.

### E. Reminders (RemindersManager.tsx)

- **Add Reminder Form** (supports two types):
  - **Customer Reminder**: pick customer, notes, target date & time.
  - **EMI Reminder**: pick active Goal/EMI plan, monthly day of month, installment amount, alert time.
- **Active Reminders List**: Shows customer & EMI reminders, toggle active/inactive switch, delete button.
- **Test Alarm Button**: Triggers an in-app test alert modal + browser/native notification preview.

### F. Settings (SettingsManager.tsx)

Organized into 4 sections:

1. **Appearance & Theme**
   - Owner Profile Card (avatar + Edit Display Name modal).
   - Theme Mode (Light / Dark with GPU transition veil).
   - Theme Palette Picker (Monolith, Obsidian, OLED, Espresso, Forest, Midnight) + Theme Intensity slider.
   - Font Pairing (Studio: Outfit/Inter or Noto Sans/Tiro; Classic: Bricolage/Manrope or Anek/Siyam Rupali) + Monospace toggle.
   - Language (English / বাংলা).
   - Number Formatting (en-IN, en-US, en-GB, de-DE).
   - Currency (BDT ৳, USD $, EUR €, GBP £, INR ₹, JPY ¥, CAD C$, AUD A$).
   - Icon Style & Fill (Linear, Line Duotone, Bold Duotone, Bold + Monochrome, Slate Stone, Cobalt Mist, Emerald Sage, Amber Warm, Custom).
   - Grain Texture (Grain, Noise, Paper, Silk, Frosted, None).
   - Popup Surface (Opaque / Transparent).
   - CLYDE Watermark toggle.
2. **Interaction & Security**
   - Sound Effects & Acoustics button (opens **Sound Effects Modal**).
   - Dashboard Upcoming Reminders toggle.
   - Dashboard Tag Intelligence Chart toggle.
   - Manage Tags button (opens **Manage Tags Modal**).
   - Haptic Feedback toggle + intensity slider.
   - Swipe Gestures toggle.
   - Turn Off All Transitions (reduced motion) toggle.
   - Custom Calculator Keypad toggle.
   - Phonetic Bangla Search toggle.
   - Biometric Authentication Lock toggle (enrolls/verifies credential).
3. **Maintenance & Backup**
   - **Auto-Merge Ledger Statements** toggle + Keep Count stepper (e.g., 5–500 entries, rounded by 5s) + warning modal.
   - Download **Archived Statements (.json)**.
   - Storage / Ledger Stats (Total Clients, Total Transactions).
   - **Save Full Backup (.json)** export.
   - **Restore / Import Backup (.json)** (opens staged progress modal).
   - Rebuild Monthly Summaries utility.
4. **App & Recovery**
   - PWA **Install App** card (dismissible, listens to beforeinstallprompt / appinstalled).
   - **Trash (Deleted Customers)** list with **Restore**, **Delete Permanently**, and **Empty Trash**.
   - **Factory Reset** button (requires typing RESET to confirm).

---

## 3. Complete Inventory of Every Modal, Window, Popup & Sheet

1. **Quick Entry Modal** (QuickEntryModal.tsx) — Sliding Due/Payment switcher, amount input with quick-increment chips, searchable customer picker (with inline quick-create customer & contact picker), live tag & Solar icon finder, notes, date picker, sticky confirm, and duplicate detection.
2. **Duplicate Entry Warning Modal** (used in both Quick Entry & Customer Ledger) — Warns when a similar amount/type/customer entry was just submitted.
3. **Edit Transaction Modal** — Edit amount, date, description, tag & custom icon; saves prior version into auditHistory.
4. **Delete Transaction Confirmation Modal** — Shows summary of the record being removed and reverses customer balance.
5. **Transaction Audit History Log Modal** — Shows current version vs. every past edited snapshot with timestamps.
6. **Point-in-Time Balance Snapshot Modal** — Shows what the account's exact running balance was right at that transaction.
7. **Pin Action Modal** — Long-press popup to pin/unpin a customer account.
8. **Delete Customer Confirmation Modal** — Soft-deletes customer to Trash (shows name, phone, balance).
9. **Phone Warning Modal** — Warns before SMS/WhatsApp/Call when a phone number is missing or invalid.
10. **Sort Dropdown Popup** — Floating anchored menu on the Customers list.
11. **Credit Card PDF Statement Cycle Choice Modal** — Lets user choose which billing cycle/period to export as PDF.
12. **Statement PDF Loading Overlay** — Progress overlay during credit card PDF generation.
13. **Receipt / Statement Preview Modal** — Previews generated **PNG Receipt** or **PDF Statement** with Download, Copy Image/Text, and Share actions.
14. **Client-Specific Statement Merge & Fresh Ledger Modal** — Two options:
    - Keep last N entries (stepper) and archive the rest.
    - Start a Fresh Ledger after a settlement (auto-downloads previous entries in background).
15. **Link Bank SMS Modal** (credit cards) — Picks SMS sender ID from recent inbox senders (or unlink) for offline auto-recording.
16. **Contact Number Picker Modal** (ContactNumberPickerModal.tsx) — Picks phone number (and optionally photo) from device contacts.
17. **Contact Photo Crop Modal** (ContactPhotoCropModal.tsx) — Interactive crop/zoom modal with HEIC conversion & compression to safe data URL.
18. **Manage Tags Modal** (ManageTagsModal.tsx) — Tabs for Due (14 default tags) and Payment (6 default tags), up to **50 total tags per type**. Hide/show defaults, create/edit/delete custom tags with color picker, full **Solar Icon Picker**, or custom uploaded logo (with image-only option & shared flag).
19. **Tag Delete Confirmation Modal** (inside ManageTagsModal.tsx).
20. **Payment Stash Modal** (PaymentStashModal.tsx) —
    - **QR Tab**: Custom squircle-style SVG QR code representing the user's stash, tap-to-copy short QR ID.
    - **Manage Tab**: Add/Edit/Delete **MFS accounts** (bKash, Nagad, Rocket w/ 12-digit validation, Upay, mCash, gpay, or Custom/Other with logo upload; Personal/Agent/Merchant type) and **Bank accounts** (preloaded Bangladesh bank database with logos, or Other Bank; **Auto-Fill from pasted bank text** parser; Account Name/Number/Branch/Routing). Includes **drag-to-reorder** handles.
    - **Bottom actions**: **Scan QR** and **Enter QR ID**.
21. **Enter QR ID Popup Modal** (inside PaymentStashModal.tsx).
22. **Delete Payment Account Confirmation Modal** (inside PaymentStashModal.tsx).
23. **QR Scanner Modal** (QrScannerModal.tsx) — Live camera scanner (jsqr) + image upload fallback to decode CLYDE payment stash QRs.
24. **Payment Stash Viewer Modal** (PaymentStashPublicView\.tsx) — In-app read-only modal viewer for someone else's scanned/resolved payment stash.
25. **Accent Color / Theme Palette Picker Modal** (AccentColorPickerModal.tsx) — Quick theme palette & intensity selector.
26. **Weather & Location Modal** (WeatherLocationModal.tsx) — Search city/town via Open-Meteo geocoding, use GPS + reverse geocode, view detailed current weather.
27. **Sound Effects & Acoustics Modal** (inside SettingsManager.tsx) — Master toggle, sound profile (Studio, Soft, Mechanical, Glass), per-channel tone presets (Deep, Balanced, Crisp, Bright) & volumes for keypad, click, touch, toggle, swipe, with live preview buttons.
28. **Edit Account Name Modal** (inside SettingsManager.tsx).
29. **Auto-Merge Warning Modal** (inside SettingsManager.tsx).
30. **JSON Backup Import Progress Modal** (inside SettingsManager.tsx) — Shows stages (parsing → saving → summaries → done), batch count, progress percentage, elapsed timer.
31. **Trash Action Confirmation Modal** (inside SettingsManager.tsx) — Confirms permanent delete or empty trash.
32. **Factory Reset Confirmation Modal** (inside SettingsManager.tsx) — Requires typing RESET.
33. **Create Goal / Reserve Modal** (GoalsManager.tsx) — Create Savings, Deposit, or Open-Ended Piggy Bank with target, frequency, installment, optional EMI principal/interest/tenure, linked customer, notes.
34. **Goal Detail Modal** (GoalsManager.tsx) — Progress, notes edit, EMI details, deposit/withdrawal form, contribution log.
35. **EMI Notification Reminder Modal** (GoalsManager.tsx) — Configure monthly day + alert time for a goal.
36. **Rename Goal Modal**, **Edit Contribution Modal**, **Delete Contribution Confirmation Modal**, **Cancel Goal Confirmation Modal**, **Reactivate Goal Confirmation Modal**, **Delete Goal Permanently Modal** (GoalsManager.tsx).
37. **Reminder Test Alert Modal** (RemindersManager.tsx).
38. **Reusable Pickers & Floating Overlays**:
    - **Custom Calculator Keypad** (CalculatorKeypad.tsx) — Slide-up arithmetic numpad (data-numpad="true", opt-out via data-numpad="false").
    - **Transaction Date Picker** (TransactionDatePicker.tsx) — Today/Yesterday shortcuts, clamped to today max.
    - **Native Pickers** (NativePickers.tsx) & **Native Color Picker** (NativeColorPicker.tsx).
    - **Bottom Sheet Drag Engine** (BottomSheet.tsx + bottomSheetEngine.ts) — 1:1 finger-tracked pull-down dismissal respecting inner scroll position.

---

## 4. Backend Systems, Data Model & Security Rules

### Firestore Collections & Subcollections

1. /users/{userId} — UserSettings (uid, displayName, email, theme, dailyReminderTime, transactionsCount, autoMergeStatements, statementKeepCount, biometricEnabled, createdAt, updatedAt). No list, no delete.
2. /users/{userId}/customers/{customerId} — Customer (name, phone, photoUrl, outstandingDue, isDeleted, deletedAt, isPinned, accountType: 'standard' | 'credit_card', billingDay, linkedSmsSender, timestamps).
3. /users/{userId}/transactions/{transactionId} — Transaction (customerId, customerName, type: 'due' | 'payment', amount, description, tag, customIcon, date, createdAt, isEdited, editedAt, promisedDate, voiceNoteUrl, voiceDuration, auditHistory[], archivedAt).
4. /users/{userId}/archived_transactions/{transactionId} — Read-only snapshot of merged/archived statements moved out of the live ledger.
5. /users/{userId}/reminders/{reminderId} — Reminder (customerId, customerName, notes, dueDate, active, type: 'customer' | 'emi', goalId, emiDayOfMonth, installmentAmount).
6. /users/{userId}/goals/{goalId} — SavingGoal (title, targetAmount, savedAmount, frequency, installmentAmount, notes, status, type: 'savings' | 'deposit', isOpenEnded, principalAmount, interestRate, interestAmount, tenure, contributions[]).
7. /users/{userId}/tag_config/{configId} (fixed doc id: default) — UserTagConfig (disabledDueTags[], disabledPaymentTags[], sharedDefaultTags[], customTags[]).
8. /users/{userId}/analytics/{docId} (fixed doc id: six_month_chart) — Rolling 6-month pre-aggregated snapshot (months: Record\<monthKey, { id, dues, payments, count }>).
9. /users/{userId}/monthly_summaries/{monthKey} (YYYY-MM) — Monthly totals (dues, payments, count, customerPayments map).
10. /users/{userId}/daily_summaries/{dayKey} (YYYY-MM-DD) — Daily summary schema defined in rules.
11. /users/{userId}/payment_stash/{docId} (fixed doc id: profile) — Private copy of owner's payment stash.
12. /payment_stashes/{userId} — **Publicly readable (**&#x61;llow get: if true; allow list: if false;**)** Payment Stash profile for QR sharing; writable only by owner.
13. /payment_qr_ids/{qrId} — **Publicly readable (**&#x61;llow get: if true; allow list: if false;**)** lookup index mapping short QR IDs to ownerUid so users can type a short code to open someone's stash.
14. /test/connection — Read-only health check doc (get: true, list/write: false).

### Security Rules & Invariants (firestore.rules + security_spec.md)

- Strict per-user isolation (request.auth.uid == userId) on all private data.
- Default deny-all fallback (match /{document=\*\*}).
- Schema allow-listing (hasOnlyAllowedFields / hasRequiredFields), strict ID regexes, positive finite amount bounds, email/URL/safe-image data-URL validators, and immutable field enforcement (userId, customerId, createdAt).
- No enumeration (allow list: if false) on users, payment_stashes, and payment_qr_ids.

### Sync, Caching & Background Logic (useLedger.ts + App.tsx)

- **Offline-first dual layer**: Firestore persistentLocalCache (multi-tab IndexedDB) + immediate localStorage mirror keys (prefixed easy_due\_\*, clyde\_\*, etc.) for 0ms startup.
- **Optimistic non-blocking writes** (commitOfflineSafe): races server ACK against a 2.5s timeout so UI stays instant on flaky/offline connections.
- **Index-free Firestore queries**: Queries transactions by customerId equality and sorts client-side (avoids composite index requirement).
- **Windowed listeners**: On-demand customer tx listener (with pagination), selected-day archive query, rolling 1-month tag intelligence window (debounced cache persist, capped at 2,500 entries), 12-month summaries + 6-month chart doc.
- **Server count sync**: Uses getCountFromServer on startup to update transactionsCount.
- **Full JSON Backup & Restore**: Exports customers, transactions, archived statements, goals, reminders, tag config, tag usage counts, preferences, user settings, and local payment stash. Import runs in stages with progress reporting and rebuilds monthly summaries.
- **Scheduled Client Notifications** (App.tsx + notifications.ts):
  - Daily Cash Summary notification at configured dailyReminderTime (deduped via last_cash_summary_date).
  - Active Customer & EMI reminder triggers.
  - Background Bank SMS auto-entry notification (on native Android).

---

## 5. Utility Engines & External Integrations

- **Weather & Geocoding** (weather.ts):
  - api.open-meteo.com/v1/forecast (current weather)
  - geocoding-api.open-meteo.com/v1/search (location search)
  - api.bigdatacloud.net/data/reverse-geocode-client (GPS reverse geocoding)
  - Cached locally with stale fallback.
- **Receipt & Statement Engine** (receiptGenerator.ts):
  - High-DPI Canvas **PNG POS Receipt** generator (light & dark themes, CLYDE watermark, tag icons/logos).
  - **Credit Card Statement PDF** generator (jspdf + embedded QR code).
  - Download, copy image/text, and native/Web Share API integration.
- **QR & Payment Stash Helpers** (paymentStash.ts):
  - Preloaded Bangladesh MFS presets (bKash, Nagad, Rocket, Upay, mCash, gpay) and Bank logo database (public/bank logo/, public/mfs logo/).
  - Free-text **Bank Details Parser** for auto-fill.
  - Compact inline payload encoding/decoding + short QR ID resolution.
  - Phone number formatting & BD mobile operator logo detection (phoneUtils.ts, public/operators/).
- **Phonetic Search** (phonetics.ts): Bangla-to-Latin transliteration and consonant normalization so users can search Bangla names by typing English letters.
- **Image Optimization** (imageOptimizer.ts): HEIC-to-JPEG conversion (heic-to), crop rect rendering, safe data-URL validation & compression.
- **Web Audio Micro-Sound Engine** (sounds.ts): Synthesized acoustic feedback for keypad/click/touch/toggle/swipe with 4 profiles and per-channel tone/volume presets (bridges to native Android AudioTrack notification stream).
- **Haptics** (haptics.ts): Calibrated multi-level vibration patterns with deduplication.
- **Bank SMS Parser** (bankSmsParser.ts): Parses amount, merchant name, date/time, and matches tags/icons from bank SMS alerts.
- **Optional Native Android Capacitor Plugins** (android/app/src/main/java/com/clyde/ledger/): Contacts picker, BiometricPrompt, Edge-to-Edge System UI insets, Haptics, Notifications, FileProvider Share, SMS receiver/inbox scanner, Sound playback.