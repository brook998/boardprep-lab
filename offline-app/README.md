# BoardPrep Offline — Android app source

This branch builds a standalone Android APK. The app loads local HTML, JavaScript and question images from the APK itself. It has no INTERNET permission and makes no network requests.

## Build
GitHub Actions builds the APK automatically when this branch is pushed. Open the repository's Actions tab, select **Build standalone Android APK**, and download the **BoardPrep-Offline-Android-APK** artifact from the completed run. Extract the artifact ZIP to get app-debug.apk.

For a local build, install JDK 17, Android SDK platform 35 and Gradle 8.9, then run:
\`\`\`sh
cd offline-app
gradle assembleDebug
\`\`\`

## Coverage in this edition
- Class 10 CBSE: original practice bank; old full-page PYQs intentionally omitted.
- Class 12 CBSE Physics: 376 cropped-image PYQs.
- Class 12 ISC Physics: 81 cropped-image PYQs.
- Practice: 349 original questions across CBSE Class 10/12 and ISC Class 12.

The image question crop is shown as an image. The source question's printed content is not OCR-converted. The app offers bookmarks, mistake review, progress tracking, instant-feedback practice, timed tests, image zoom and filters.

Progress and bookmarks are stored in the Android WebView's local storage on that device. Clearing app data resets them. This debug APK is directly sideloadable; it is not Play Store-signed.