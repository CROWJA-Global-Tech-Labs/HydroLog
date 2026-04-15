# HydroLog

Daily water-intake tracker. Notification-driven wellness apps have best-in-class DAU/MAU — every reminder is an app-open, every app-open is a banner-ad impression.

## Stack
- Java 17, Material Components, ViewBinding
- SharedPreferences keyed by local date (auto midnight reset)
- AdMob SDK 23 + UMP SDK 2.2

## Play Store compliance
- [x] `allowBackup=false`, data-extraction rules exclude ads prefs
- [x] Privacy Policy screen in toolbar overflow
- [x] Only `INTERNET` + `ACCESS_NETWORK_STATE` permissions — notification/alarm perms deferred until v1.1 actually uses them (unused perms are a Play review red flag)
- [x] English default strings + Indonesian (`values-id`) translation
- [x] No interstitials — glance-and-log use case; banner is sufficient
- [ ] Add real Privacy Policy URL in Play Console listing before publish
- [ ] Replace test AdMob unit IDs

## Roadmap
- v1.1: Hourly reminders (AlarmManager + `POST_NOTIFICATIONS`)
- v1.2: Weekly chart, custom glass sizes unlocked by rewarded ad
