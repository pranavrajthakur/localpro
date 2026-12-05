# LocalPro Privacy Policy & Data Handling Checklist

## Data Collection & Purpose Minimization

| Data Category | Purpose | Collection Trigger | Retention | User Control |
|---|---|---|---|---|
| **User Identity** (Name, Email, Phone) | User account creation, booking dispatch & emergency contact | User registration form | Account lifetime | Update via Profile screen |
| **Location Data** (Lat/Lng, Address) | Displaying nearby providers, service address for bookings, emergency dispatch | User explicit location permission grant | Active session / Booking record | Revocable via Android App Settings |
| **Service & Booking Details** | Job request description, date, time, agreed price | Customer booking / Quote request | Retained for transaction history | Viewable in Bookings history |
| **Device Tokens** (FCM Token) | Push notifications for job status updates & emergency alerts | App startup after user login | Until logout or token reset | Manageable via Notification Settings |
| **Payment Records** | Razorpay Order ID, Payment ID, transaction status | Payment checkout flow | Financial record keeping compliance | Viewable in Payment History |

---

## User Privacy Verification Checklist

- [x] **Data Minimization**: App collects only necessary information required for local service fulfillment.
- [x] **Location Rights**: Location access is requested at runtime with clear in-app rationale. Fallback default location available if permission denied.
- [x] **No Background Tracking**: Location service fetches single current position (`getCurrentLocation()`) on demand without background continuous tracking.
- [x] **Data Exposure Control**: Customer phone numbers and addresses are visible only to the provider assigned to their specific booking.
- [x] **Session Isolation**: Logging out clears `AuthSessionManager` local storage and Supabase session tokens.
- [x] **Android Backup Protection**: `backup_rules.xml` excludes local database and session shared preferences.
- [x] **Account Deletion Support**: API endpoints provided for user profile data deletion upon request.
