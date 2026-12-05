# LocalPro Owner Action & Configuration Manual

This document outlines the **exact manual steps** the application owner must execute before publishing LocalPro to production or Google Play Store.

---

## Step 1: Secure Production Keys in `local.properties`
Ensure your root `local.properties` file has valid production keys configured:

```properties
SUPABASE_URL="https://your-production-project.supabase.co"
SUPABASE_ANON_KEY="your-production-anon-key"
MAPS_API_KEY="AIzaSy...your-restricted-google-maps-key"
RAZORPAY_KEY_ID="rzp_live_...your-live-razorpay-key-id"
```

> ⚠️ **Google Maps Key Restriction**: Restrict your Google Maps API key in Google Cloud Console to your Android application package name (`com.example.ca4localpro`) and SHA-1 fingerprint.

---

## Step 2: Configure Release Keystore Signing
1. Generate a production keystore file (`release-key.jks`) using Keytool:
   ```bash
   keytool -genkey -v -keystore release-key.jks -alias localpro_alias -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Store `release-key.jks` securely in a local folder outside version control.
3. Add signing configuration to `app/build.gradle.kts` or supply the keystore in Android Studio via **Build -> Generate Signed Bundle / APK**.

---

## Step 3: Google Play Console Setup
1. Log into [Google Play Console](https://play.google.com/console).
2. Create a new application entry named **LocalPro**.
3. Fill out the **Data Safety Form** based on [docs/PLAY_STORE_PREPARATION.md](file:///C:/Users/Prana/AndroidStudioProjects/Ca4localpro/docs/PLAY_STORE_PREPARATION.md).
4. Fill out the **Content Rating Questionnaire**.
5. Provide **App Access** test credentials (`customer@localpro.dev` / `Customer@123`).
6. Upload store graphic assets (512x512 icon, 1024x500 feature graphic, and phone screenshots).

---

## Step 4: Host Privacy Policy & Account Deletion URLs
Host public webpages for:
- Privacy Policy: `https://yourdomain.com/privacy`
- Account Deletion Request Form: `https://yourdomain.com/delete-account`

Enter these URLs into Google Play Console Store Listing and Store Presence sections.

---

## Step 5: Upload Release Build
Upload the generated release bundle (`app/build/outputs/bundle/release/app-release.aab`) to the Google Play Console **Internal Testing** track first for final verification before promoting to Production.
