# LocalPro Production Environment Configuration Guide

## Overview
This document specifies the required environment variables, configuration parameters, and build variant setups for deploying LocalPro to production.

---

## 1. Environment Secrets Setup (`local.properties`)
Create or configure `local.properties` in the root of the project (never commit `local.properties` to source control):

```properties
# Supabase Production Configuration
SUPABASE_URL="https://your-production-project.supabase.co"
SUPABASE_ANON_KEY="your-production-anon-key"

# Google Maps SDK Key
MAPS_API_KEY="AIzaSy...your-production-google-maps-key"

# Razorpay Production Key ID
RAZORPAY_KEY_ID="rzp_live_...your-production-key-id"
```

---

## 2. Dependency Injection Variants
- **Release Variant (`src/release`)**:
  - Uses `RemoteAuthDataSource` for Supabase authentication.
  - Uses `RemoteBookingRepository`, `RemotePaymentRepository`, `RemoteEmergencyRepository`, `RemoteQuoteRepository`, `RemoteNotificationRepository`, `RemoteReviewRepository`, `RemoteUserRepository`, and `RemoteServiceRepository`.
- **Debug Variant (`src/debug`)**:
  - Uses `TemporaryAuthDataSource` and mock fallback repositories for offline development and local UI testing.

---

## 3. ProGuard / R8 Obfuscation Rules (`keepRules/rules.keep`)
Verify that R8 rules protect model serializable classes while shrinking APK binaries:
- Keep `com.example.ca4localpro.data.**` serialization DTOs.
- Keep Supabase & Ktor DTO models.
- Keep Razorpay SDK classes.

---

## 4. Release Build Verification Command
Run the release build task to verify output:
```bash
./gradlew :app:assembleRelease
```
