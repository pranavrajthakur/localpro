# LocalPro Security Policy & Architecture

## Security Overview
LocalPro is an on-demand local services platform connecting Customers and Service Professionals (Providers).
Security and user data privacy are foundational pillars of our platform architecture.

---

## 1. Authentication & Authorization
- **Authentication**: Powered by Supabase Auth (JWT & Refresh Token based session management).
- **Password Standards**: Enforced minimum 6+ characters, email verification in production, and hashed credential storage via Supabase Auth engine.
- **Role Isolation**: Three distinct user roles exist: `CUSTOMER`, `PROVIDER`, and `ADMIN`.
  - Self-assignment of `ADMIN` role is blocked at API and client registration boundaries.
  - Role switching between `CUSTOMER` and `PROVIDER` requires backend ownership of both profile records.
- **Session Management**: Session tokens are stored in `localpro_secure_session` SharedPreferences. Android AutoBackup rules explicitly exclude session files and database files from cloud synchronization and device transfers.

---

## 2. Database & Row Level Security (RLS)
Every PostgreSQL table in Supabase has Row Level Security (RLS) enabled:
- **`profiles`**: Public read access to provider public info; write access restricted strictly to `auth.uid() = id`.
- **`providers`**: Public read access for active/verified listings; update restricted to `auth.uid() = id`.
- **`bookings`**: Read/Update access strictly restricted to involved customer (`auth.uid() = customer_id`) and provider (`auth.uid() = provider_id`).
- **`emergency_requests`**: Open emergency dispatches visible to verified providers; status transition to `PROVIDER_ACCEPTED` uses atomic query filtering (`status = 'REQUESTED'`) to prevent race conditions.
- **`custom_quote_requests` & `provider_quotations`**: Scoped strictly to request owner and submitting providers.
- **`payments`**: Transaction records visible only to the paying customer and receiving provider. Status updates are verified against signature payloads.
- **`notifications` & `device_tokens`**: Device token registration and inbox items restricted to `auth.uid() = user_id`.
- **`reviews` & `review_reports`**: Reviews readable publicly when published; review reporting open to authenticated users.

---

## 3. Payment Security (Razorpay Integration)
- **Client Credentials**: Only public key ID (`RAZORPAY_KEY_ID`) is exposed to the Android client via `BuildConfig`.
- **Secret Protection**: Razorpay API secrets and Webhook signing secrets reside exclusively on secure backend servers / Edge Functions.
- **Payment Verification**: Client verification checks require valid Order ID, Payment ID, and Signature payloads. Production transactions are reconciled asynchronously via Razorpay Webhooks.

---

## 4. AI Security & Privacy
- **AI Integrations**: Intent parsing and review summarization run through server-side proxies or fallback models.
- **API Keys**: No third-party AI service keys are embedded in client APK binaries.
- **Action Guardrails**: AI cannot autonomously execute payments, create bookings, approve refunds, or elevate user privileges. All AI outputs are informational intent wrappers (`AiSearchIntent`, `AiReviewSummary`).

---

## 5. Android Client Hardening
- **Network Security**: HTTPS enforced across production endpoints; cleartext HTTP traffic disabled.
- **Permissions**: Minimal required permissions requested (`INTERNET`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `POST_NOTIFICATIONS`).
- **Exported Components**: Non-essential activities and receivers set to `android:exported="false"`. `LocalProMessagingService` is un-exported.
- **Data Protection**: Sensitive preference stores excluded from Android Backup via `backup_rules.xml` and `data_extraction_rules.xml`.

---

## 6. Reporting Vulnerabilities
If you discover a security issue or vulnerability in LocalPro, please email security@localpro.example.com. Do not open public GitHub issues for security vulnerabilities.
