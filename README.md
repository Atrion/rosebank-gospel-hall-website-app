# Rosebank Gospel Hall App

![Rosebank Gospel Hall App](play-store/feature-graphic-1024x500.png)


A native Android app for [Rosebank Gospel Hall](https://rosebankgospelhall.ca/), a Gospel Hall Assembly in Rosebank, Prince Edward Island.
It brings the assembly website's messages, videos, audio and key pages into a fast, easy-to-read app.

## Screenshots

<p align="center">
  <img src="docs/screenshots/01-home.webp" width="160" alt="Home screen with the latest posts">
  <img src="docs/screenshots/02-posts.webp" width="160" alt="Posts with filters and sorting">
  <img src="docs/screenshots/03-watch.webp" width="160" alt="Watch tab with video posts">
  <img src="docs/screenshots/04-listen.webp" width="160" alt="Listen tab with audio posts">
</p>
<p align="center">
  <img src="docs/screenshots/05-settings.webp" width="160" alt="Settings for theme, text size and notifications">
  <img src="docs/screenshots/06-more.webp" width="160" alt="More menu with Live, Resources and Contact">
  <img src="docs/screenshots/07-live.webp" width="160" alt="Live screen when there is no broadcast">
</p>

## Install

**Google Play:** [Rosebank Gospel Hall App](https://play.google.com/store/apps/details?id=ca.rosebankgospelhall.app)

More details and screenshots: [fromgravelhill.ca/rosebank-gospel-hall-app](https://fromgravelhill.ca/rosebank-gospel-hall-app/)

**Direct download:** get the latest `.apk` from the [Releases](../../releases) page and open it on your Android phone.
You may need to allow installs from your browser. The Google Play and direct-download versions are signed
differently, so switching between them means uninstalling first.

## Features

- **Home** with the latest posts, quick links to each kind of content, and visit details
- **Posts** with filters for every category and tag on the site, search, and sorting (newest, oldest, A to Z, Z to A)
- **Listen** and **Watch** tabs with their own filters and sorting
- **Audio player** that keeps playing in the background with lock-screen controls, speed control and skip buttons
- **Video player** that plays YouTube and other videos inside the app, full screen
- **Live** button in the More tab that plays the YouTube live broadcast in the app, or explains when there is none
- **Saved posts** for reading again later, available offline
- **Info pages**: What We Believe, Resources, Free Food Hamper and Contact (call, email, directions)
- **Reading comfort**: light, dark or system theme and adjustable text size
- **Optional notifications** when a new post is published
- Links between posts and pages open inside the app

## How content is loaded

The app reads from the public website, so anything published there appears in the app without an update:

- Posts come from the site's WordPress REST API, with the RSS feed as a backup.
- Pages are read from the API, or from the live page if the API returns nothing.
- Posts and pages are kept on the device for offline reading.
- Layouts adjust to phones, tablets and turned screens.
- The launcher icon is made from the website's favicon. To use a different image, add a square `icon/logo.png`.

## Privacy

- No accounts, no ads, no analytics and no tracking.
- The app only talks to rosebankgospelhall.ca and the video hosts used by posts (such as YouTube).
- Saved posts and settings stay on the device.
- Permissions: internet access, notifications (optional) and background audio playback.
- Read the full [privacy policy](https://fromgravelhill.ca/rosebank-gospel-hall-app/privacy/).

## Project layout

```
shared/   Screens, website loading, content parsing, saved posts and settings (both phones)
app/      Android app: start-up, video screen, background audio, new-post alerts
iosApp/   iPhone app: start-up, video screen, audio player, alerts
```

Built with Kotlin, Compose Multiplatform (Material 3), Navigation Compose, Ktor, Ksoup and Coil,
with Media3 and WorkManager on Android and AVFoundation on iPhone.
Minimum versions: Android 8.0 (API 26), iOS 15. See [IPHONE.md](IPHONE.md) for the iPhone build.

## Credits

Built and maintained by [From Gravel Hill Enterprises](https://fromgravelhill.ca/) for Rosebank Gospel Hall.

## License

The source code is released under the [Apache License 2.0](LICENSE); see also [NOTICE](NOTICE).
The Rosebank Gospel Hall name, logo, sermons, articles and images are not covered by this license
and remain the property of the assembly and their respective authors.

## Content

All sermons, articles, images and text belong to Rosebank Gospel Hall and their respective authors.
For questions about the assembly or its content, visit [rosebankgospelhall.ca](https://rosebankgospelhall.ca/).
