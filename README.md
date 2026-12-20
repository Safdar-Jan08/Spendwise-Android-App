## Assignment 4 - New Features
- **Offline support:** all data is stored locally in SQLite (expenses, categories) and SharedPreferences (budget, sort, theme, saved exchange rates). The app works fully without internet.
- **Cloud sync:** Cloud Sync screen uploads/downloads expenses, categories and budget to Firebase Realtime Database (REST API). Download merges data without creating duplicates.
- **Web services:** `ApiClient` (HttpURLConnection, background thread) calls a live exchange-rate API and the Firebase REST API. Last rates are cached for offline use.
- **Postman:** the GET, PUT and DELETE requests were tested in Postman (collection "SpendWise API").
- **WebView:** Mini Browser with address bar, search, back/forward/reload, progress bar and a local HTML help page loaded from assets.
- **Notifications (optional):** reusable `NotificationHelper.show()` for budget warnings, budget exceeded and sync results.
- **Map (optional):** "Nearby ATMs" opens Google Maps through an implicit Intent.

## Navigation Flow
Splash -> Login -> Home (Drawer + Tabs)
Drawer -> Online tools -> Cloud Sync / Exchange Rates / Mini Browser / Nearby ATMs
Add Expense -> budget check -> notification
