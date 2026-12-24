# Rosebank Gospel Hall App on iPhone

This branch (`iphone`) builds the Rosebank Gospel Hall App for iPhone with Compose Multiplatform,
while the Android app keeps building from the same shared code. Nothing here changes `main`,
the Android releases or the Google Play uploads.

Built and maintained by From Gravel Hill Enterprises (https://fromgravelhill.ca/).

## How the project is laid out

| Folder | What it holds |
| --- | --- |
| `shared/` | Everything both phones share: all screens, the post and page loading, saved posts, settings and the new-post check. |
| `shared/src/commonMain` | The shared Kotlin code (moved here from `app/src/main/java/.../ui` and `.../data`). |
| `shared/src/androidMain` | Android storage (same settings file and saved-post files as before) and Android networking. |
| `shared/src/iosMain` | iPhone storage, iPhone networking and the bridge to the Swift code. |
| `shared/src/commonTest` | Tests for post loading, page parsing, dates, saved posts, settings and the new-post check. |
| `app/` | The Android app: start-up screen, video screen, background audio service, new-post alerts. Same app id (`ca.rosebankgospelhall.app`) and version settings as before. |
| `iosApp/` | The iPhone app shell in Swift: start-up, video screen, audio player, alerts and background checks, app icon. |
| `iosApp/project.yml` | Describes the Xcode project. GitHub creates `iosApp.xcodeproj` from it with XcodeGen. |
| `.github/workflows/iphone.yml` | The iPhone branch build. Runs only on the `iphone` branch. |

## Versions

The iPhone app uses the same version as Android: `appVersion` in `app/build.gradle.kts`.
The iPhone build number is the same as the Android version code (1.7.3 becomes 10703).
Raise the patch number by 1 for each release, as on Android.

## Tools on this branch

- Kotlin 2.2.21 with the Compose compiler plugin (main still uses Kotlin 1.9.24)
- Compose Multiplatform 1.9.3 (Jetpack Compose 1.9 on Android)
- Android Gradle Plugin 8.9.1 and Gradle 8.14.3, unchanged
- Ktor and Ksoup for loading posts and pages (OkHttp still does the networking on Android), Coil 3 for pictures
- A Gradle wrapper (`gradlew`), so Xcode and GitHub use the same Gradle version
- Xcode 26 on GitHub's Mac machines, with 26.0 preferred because Kotlin 2.2.21 is made for it

The newer Kotlin is part of the toolchain upgrade that was planned for a later Android release. It stays on this branch until the branch is merged.

## What GitHub builds on every push to `iphone`

1. **Android still builds from the shared code:** runs the shared tests, builds an Android test APK and a release build. The test APK installs beside the Google Play app as "Rosebank (test)".
2. **iPhone app:** runs the shared tests on the iPhone simulator, creates the Xcode project, builds the app for the simulator and for a real iPhone (unsigned), opens it in the simulator and takes screenshots.
3. **Signed build for TestFlight and the App Store:** off until it is set up (see below).

Downloads appear at the bottom of each run's page under Artifacts:

| Artifact | What it is |
| --- | --- |
| `iphone-screenshots` | The Home screen in the iPhone and iPad simulators, plus the app's log from each. |
| `iphone-simulator-app` | The app for the iPhone simulator (zip). |
| `android-test-build` | The Android test APK built from the shared code. |
| `iphone-xcode-project` | The generated Xcode project (zip). Unzip it into `iosApp/` in a copy of this branch. |

Artifacts are kept for 14 days. In a public repository anyone signed in to GitHub can download them.

## The private iPhone app file (.ipa)

An `.ipa` is the iPhone version of an `.apk`. Every push to `iphone` puts one in a private draft release named
`iphone-v` plus the version, for example `iphone-v1.7.3`. Find it on the repository's **Releases** page; only people with write
access can see a draft. While the version stays the same, each build replaces the file.

- `RosebankGospelHallApp-1.7.3-unsigned.ipa` comes from every build. Apple requires a signature, so an iPhone or iPad will not
  install it as it is.
- `RosebankGospelHallApp-1.7.3-signed.ipa` is added once the App Store set-up below is done. It is for TestFlight and the App Store,
  not for installing directly.

Never click **Publish** on this draft.

## Trying the iPhone app

- **Without a Mac:** look at the `iphone-screenshots` artifact from the latest run. The simulator app can also be run in a web browser with a hosted simulator service such as Appetize.io by uploading the `iphone-simulator-app` zip.
- **On a Mac with Xcode:** unzip the simulator app, open Simulator (Xcode, Open Developer Tool, Simulator) and drag `RosebankGospelHall.app` onto the simulator window.
- **To build on a Mac:** install Xcode, a JDK 17 and XcodeGen (`brew install xcodegen`), then run `xcodegen generate` in `iosApp/` and open `iosApp.xcodeproj`. The first build downloads the Kotlin tools and takes several minutes.

## Real iPhones and the App Store (later)

These steps need a paid Apple Developer Program membership. Nothing below is needed for the simulator builds.

1. **Join the Apple Developer Program** at developer.apple.com/programs. Joining as an organization (From Gravel Hill Enterprises or the assembly) needs a D-U-N-S number; joining as an individual does not.
2. **Register the app id:** in Certificates, Identifiers & Profiles, add an App ID with the bundle id `ca.rosebankgospelhall.app`.
3. **Make a distribution certificate** without a Mac, in Git Bash on Windows:
   ```
   MSYS_NO_PATHCONV=1 openssl req -new -newkey rsa:2048 -nodes -keyout rosebank-ios.key -out rosebank-ios.csr -subj "/CN=From Gravel Hill Enterprises/C=CA"
   ```
   Upload `rosebank-ios.csr` under Certificates, choose Apple Distribution, and download `distribution.cer`. Then:
   ```
   openssl x509 -inform DER -in distribution.cer -out distribution.pem
   openssl pkcs12 -export -legacy -inkey rosebank-ios.key -in distribution.pem -out rosebank-ios.p12
   ```
   Choose a password when asked. Keep the `.key` and `.p12` files private and out of the repository.
4. **Make a provisioning profile:** under Profiles, add an App Store Connect profile for the App ID and certificate, and download it.
5. **Turn the files into text for GitHub** in PowerShell:
   ```
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("rosebank-ios.p12")) | Set-Clipboard
   ```
   Do the same for the `.mobileprovision` file.
6. **Add repository secrets** (Settings, Secrets and variables, Actions):
   - `IOS_CERTIFICATE_P12_BASE64`: the `.p12` text
   - `IOS_CERTIFICATE_PASSWORD`: the `.p12` password
   - `IOS_PROVISIONING_PROFILE_BASE64`: the profile text
   - For automatic TestFlight uploads (optional): an App Store Connect API key (Users and Access, Integrations, App Manager role) as `APP_STORE_CONNECT_KEY_ID`, `APP_STORE_CONNECT_ISSUER_ID` and `APP_STORE_CONNECT_KEY_P8` (the whole `.p8` file text).
7. **Create the app in App Store Connect** with the bundle id `ca.rosebankgospelhall.app`, the name Rosebank Gospel Hall and the privacy policy link https://fromgravelhill.ca/rosebank-gospel-hall-app/privacy/.
8. **Answer App Privacy** in App Store Connect with **Data Not Collected**, matching the app's privacy manifest
   (`iosApp/iosApp/PrivacyInfo.xcprivacy`). Before submitting, make sure the privacy policy page mentions iPhone.
9. **Turn the signed build on:** add a repository variable `IOS_STORE_BUILD` with the value `true` (Settings, Secrets and variables, Actions, Variables). Each push to `iphone` then adds a signed `.ipa` to the private draft release and, with the API key, uploads it to TestFlight.

Because the app also runs on iPad, App Store Connect asks for iPad screenshots as well as iPhone ones. Once a version with iPad support
is on the App Store, later versions must keep supporting iPad.

Apple reviews apps that show website content closely (App Review Guideline 4.2). This app uses its own screens, an audio player with lock-screen controls, an in-app video player, saved posts and new-post alerts, which is the kind of app that guideline expects. Mention those features in the review notes.

## Differences from the Android app

- **New-post alerts:** iOS decides when background checks run. They usually happen a few times a day, but can be late or skipped if the app is rarely opened or Background App Refresh is off. Android checks about every 12 hours. Background checks never run in the simulator.
- **Live button:** the live check sends the same request as Android, but iPhone networking may handle one of its headers differently. If it says it could not check, the "Open our YouTube channel" button still works.
- **Directions** open Apple Maps; **Call** and **Email** use the iPhone's phone and mail apps.
- **Saved posts and settings** are kept separately on each phone.
- **iPad and Android tablets** share the same tablet layouts: side menu, two or three posts across, and a comfortable reading width.
  The layout follows the size of the window, so it also adjusts when the screen is turned or shared with another app.
- **Call** on an iPad that can't place calls shows the number, with a button to copy it.
- **Headings** use the iPhone's own serif font, so they look slightly different.

## Keeping the branches in step

Android changes made on `main` later can be merged into `iphone`. The screens now live in
`shared/src/commonMain/kotlin/ca/rosebankgospelhall/app/ui/`, so a change to a screen on `main`
belongs in the same file there. Git normally follows the move when merging.
