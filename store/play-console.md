# Play Console upload notes

- App type: App; category: Auto & Vehicles; pricing: Free; contains ads: No.
- Package: `com.siwanonts.obdmonitor`; version: `1.0.0` (`versionCode` 10); minimum Android 8.0 (API 26); target Android 16 (API 36).
- Upload the signed `.aab` from `app/build/outputs/bundle/release/` to the chosen test or production track.
- Store listing title, descriptions, contact email, privacy URL, and release notes are in [listing.md](listing.md).
- Graphics: 512 × 512 app icon (32-bit PNG with alpha), 1024 × 500 feature graphic (24-bit PNG/JPEG, no alpha), and at least two phone screenshots. Files are in `store/assets/`.
- Data safety: the app itself does not transmit data off the device and has no account, ads, analytics, Internet permission, or third-party SDK. Bluetooth adapter address, vehicle readings, and SoH history are handled locally. JSON export is user initiated and saved to the destination the user chooses. Verify the Data safety answers in Play Console against the shipped build.
- App access: no login. Target audience: adults; app is not designed for children. Content rating: complete the Play Console questionnaire accurately.
- This is an independent app. Do not claim affiliation with ORA, GWM, or an adapter manufacturer.
- The privacy policy must be live at `https://siwanont.fyi/privacy-policy?app=obdmonitor` before store submission. The policy source is [privacy-policy.md](privacy-policy.md) and is also intended for `content/privacy/obdmonitor.md` in the `mysite` project.

## Signing without storing secrets in Git

The release Gradle configuration reads these environment variables:

```text
OBD_UPLOAD_STORE_FILE
OBD_UPLOAD_STORE_PASSWORD
OBD_UPLOAD_KEY_ALIAS
OBD_UPLOAD_KEY_PASSWORD
```

Use the private `google-play-upload.jks` file and its matching 1Password entry. `python3 scripts/build_release.py` reads the existing 1Password item when the variables are absent. Never commit the keystore or passwords. The Play Console should use Google Play App Signing; this keystore is the upload key.
