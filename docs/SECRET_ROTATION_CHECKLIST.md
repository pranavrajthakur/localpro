# LocalPro Secret Rotation Checklist & Plan

## Secret Inventory & Scope

| Key / Credential | Scope | Rotation Frequency | Emergency Trigger |
|---|---|---|---|
| **Supabase Anon Key** | Client APK & Web | Annual / On Leak | Compromised repo / public leak |
| **Supabase Service Role Key** | Backend / Edge Functions ONLY | Bi-Annual | Unauthorized DB changes |
| **Razorpay Live Key ID** | Client APK | Annual | Dashboard alert |
| **Razorpay Secret Key** | Backend Webhook Handler ONLY | Bi-Annual / Immediate | Webhook forgery attempt |
| **Google Maps API Key** | Client APK Manifest | Annual | Quota exhaustion / Unauthorized usage |
| **FCM Server Key / Service Account** | Backend Push Service ONLY | Annual | Suspicious notification dispatches |

---

## Standard Rotation Procedure

### 1. Supabase Anon Key Rotation
1. Log into Supabase Dashboard -> Project Settings -> API.
2. Generate a new Anon API Key.
3. Update `local.properties` with new `SUPABASE_ANON_KEY`.
4. Trigger new production APK build (`:app:assembleRelease`).
5. Revoke old Anon API Key in Supabase Dashboard after client grace period.

### 2. Razorpay Key Rotation
1. Log into Razorpay Dashboard -> API Keys.
2. Generate New Key Pair (Live Key ID & Secret).
3. Update backend Edge Function / Server webhook verifier with new Secret Key.
4. Update `local.properties` (`RAZORPAY_KEY_ID`) for Android build.
5. Deactivate old key pair in Razorpay Dashboard.

---

## Verification Steps After Rotation
- [ ] Run automated authentication test with new Supabase key.
- [ ] Test Google Maps tile rendering with updated Maps API key.
- [ ] Perform ₹1 test payment checkout using updated Razorpay Key ID.
- [ ] Verify push notification dispatch with FCM server credentials.
