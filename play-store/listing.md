# Google Play listing

Text and answers for the Play Console. Nothing here is used by the app itself.

## Store listing

**Store page:** https://play.google.com/store/apps/details?id=ca.rosebankgospelhall.app

**App name** (30 characters or fewer)
Rosebank Gospel Hall App

**Short description** (80 characters or fewer)
Read, watch and listen to messages from Rosebank Gospel Hall, Rosebank PEI.

**Full description**
Rosebank Gospel Hall App brings the messages, videos and audio from Rosebank Gospel Hall, a Gospel Hall Assembly in Rosebank, Prince Edward Island, into one easy-to-use app.

WHAT YOU CAN DO
• Browse every post, with filters for each category and tag, search and sorting
• Listen to audio messages, even with the screen off, with lock-screen controls, speed and skip buttons
• Watch videos full screen inside the app
• Watch our live broadcast when we are on air
• Save posts to read again later, even without a connection
• Read What We Believe, the Free Food Hamper page and Resources
• Call, email or get directions to the hall
• Choose a light or dark theme and make the text larger
• Use it on a phone or a tablet, with a layout that fits each
• Optionally get a notification when a new post is published

PRIVATE AND SIMPLE
No accounts, no ads and no tracking. Saved posts and settings stay on your device.

ABOUT
Messages and articles come from rosebankgospelhall.ca and belong to Rosebank Gospel Hall and their authors. The app is built and maintained by From Gravel Hill Enterprises (fromgravelhill.ca). The source code is open under the Apache License 2.0.

**Category:** Lifestyle  (Books & Reference is also reasonable)
**Contact website:** https://fromgravelhill.ca/
**Contact email:** the address you want shown publicly (required)
**Privacy policy URL:** https://fromgravelhill.ca/rosebank-gospel-hall-app/privacy/

## Graphics

- App icon, 512 x 512 PNG: downloaded from each build run (Actions, then the run, then the `play-store-icon` artifact)
- Feature graphic, 1024 x 500: `play-store/feature-graphic-1024x500.png`
- Tablet screenshots (7-inch and 10-inch): recommended since 1.7.3 added tablet layouts
- Phone screenshots (at least 2, up to 8): take them on your phone. Suggested: Home, Posts with filters, a post with the audio player, the video player, Saved posts, and Settings.

## App content answers

- **App access:** all functionality is available without logging in
- **Ads:** no ads
- **Target audience:** 18 and over (or 13 and over). Avoid choosing under 13, which triggers the Families policy.
- **Content rating questionnaire:** religious content; no violence, no user-generated content, no purchases
- **News app / government app / financial features / health features:** none
- **Data safety:** no data collected and no data shared. Data is encrypted in transit (the app uses HTTPS only). Videos play in the YouTube, Vimeo or Rumble player; those services' own policies apply and are mentioned in the privacy policy.
- **Foreground service (media playback):** audio messages keep playing with the screen off, with notification and lock-screen controls. If asked for a video, record a short screen capture of audio playing in the background.
- **Permissions:** internet; notifications (optional, asked inside the app); foreground service for audio playback

## Release steps

1. Open the private draft release named `play-v` plus the version (Releases page; only people with write access can see it). Download the `.aab` file.
2. Play Console, Production, Create new release. Upload the `.aab`. Use Internal testing first if you want to try it from Google Play.
3. Copy the release name and the release notes from the draft release.
4. A warning about native code and debug symbols is expected and does not block the release. It is about a small drawing library from Google that comes without symbols.
5. Review and send for review. Then delete the draft on GitHub, and never click Publish on it.

Every upload needs a higher version number than the last. The `appVersion` line in `app/build.gradle.kts` provides this (1.7.3 gives version code 10703).
