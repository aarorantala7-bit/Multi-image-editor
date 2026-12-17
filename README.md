# Multi-Image Editor — 0.1.0
Native offline Android prototype (Android 8+). Import several images, compose a grid or overlay, rotate the main image, export PNG, maintain a private tagged reference collection, and design multi-character 2D poses. Reference mode can include matching library images in the composite. Each pose has a stable ID and explicit gender/reference assignment. No automatic gender inference. No generative model, pose extraction, or model training yet; the library is retrieval, not neural training. Use images you have permission to edit.

## APK
Open Actions → Android APK → latest successful run → Artifacts → MultiImageEditor-debug. Extract the APK. Debug builds are for testing, not production release. The workflow runs on pushes and manual dispatch, using JDK 17, Gradle 8.9, Android SDK 35. Local equivalent: gradle :app:assembleDebug.
