# BoardPrep Offline — native Android app

This is a native Android application built with the Android SDK and Java standard Android UI classes. It does not use WebView, HTML, JavaScript, a browser, a backend, login, or third-party runtime libraries. The manifest does not request INTERNET permission. Once installed, the app works offline. The APK is directly sideloadable; no Play Store is required.

## Build
GitHub Actions builds the native APK when this branch is pushed. Open the repository's Actions tab, select **Build native offline Android APK**, and download the **BoardPrep-Native-Offline-APK** artifact from the completed run. Extract the artifact ZIP to get `app-debug.apk`.

For a local build, install JDK 17, Android SDK platform 35 and Gradle 8.9, then run:
```sh
cd offline-app
gradle assembleDebug
```

## Content bundled in the APK
- Class 12 CBSE + ISC Physics: 630 cropped-image PYQs (549 CBSE and 81 ISC).
- Practice: 349 original questions across CBSE Class 10/12 and ISC Class 12.

## Class 10 image PYQ pack
The 739-question Class 10 CBSE Science upload (655 MCQ/Assertion–Reason and 84 numerical, 2023–2026) is supported through the native **Import Class 10 cropped PYQs** action. Select the supplied `BoardPrep_Class10_CBSE_Science_2023-2026_UPLOAD.zip` once from device storage. The app copies its approved question JSON and 739 source images into private app storage; it does not need the ZIP afterwards. Held/review-only records are excluded. This import is necessary because the uploaded ZIP is not part of the Git repository's source tree.

## Study tools
Native board/class/source/subject/chapter/year filters, text search, practice sessions, timed tests, bookmarks, mistake review, image zoom, instant feedback and locally saved progress. Class 10 numerical PYQs are treated as self-check items and are not falsely auto-scored. The question image is authoritative; noisy OCR is not displayed as the question.

Progress and bookmarks are stored in the app's private local preferences. Clearing app data resets them. No account, server, website or network connection is needed after installation.
