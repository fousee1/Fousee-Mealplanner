# Keeping Meal Planner Updates Synced & Safe

This project is set up so future APK updates install cleanly over older versions without losing any household data:

1. **Keep the same `applicationId`:** Do not change `com.aistudio.mealplanner.kqvtzr` in `app/build.gradle.kts`. Android uses it to treat a new build as an update to the existing app.
2. **Keep the same signing keys:** Never delete or replace `signingConfigs` in `app/build.gradle.kts` or your upload/debug keystore. Android blocks updates signed with a different key.
3. **Bump `versionCode` for new releases:** When building a new release APK/AAB in `app/build.gradle.kts`, increment `versionCode` (e.g., `1` -> `2`) and update `versionName` (e.g., `"1.0"` -> `"1.1"`).
4. **All user data lives in Firebase Firestore:** Meals, custom edits, weekly plans, pantry quantities, expiry dates, shopping lists, price-match settings, postal code, and action items are stored in the cloud (`households/{id}/data/*`), not only on the phone. Future code updates never wipe them.
5. **Non-destructive migrations:** New starter recipes are merged automatically on open (`autoMergeAllRecipesIfNeeded`) without overwriting saved edits, photos, or amounts.
6. **Before pushing to GitHub:** Secrets (`.env`) and `debug.keystore` are already excluded via `.gitignore`. Use the **GitHub** panel in AI Studio to push changes from this workspace to your repo.
