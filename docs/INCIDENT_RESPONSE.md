# LocalPro Incident Response Plan

## 1. Incident Severity Definitions

| Level | Definition | Response SLA | Action Required |
|---|---|---|---|
| **CRITICAL** | Active data breach, backend credentials leaked, unauthorized financial transaction | < 1 hour | Immediate credential revocation, service maintenance mode, emergency hotfix release |
| **HIGH** | Service outage affecting bookings/payments, RLS policy bypass | < 4 hours | Backend hotfix deployment, affected user notification |
| **MEDIUM** | Non-critical feature failure, UI data inconsistency | < 24 hours | Standard hotfix build & patch deployment |
| **LOW** | Minor UI glitch or non-sensitive log warning | Next Sprint | Bug triage & routine release inclusion |

---

## 2. Response Steps

```
[Detect / Report] -> [Containment] -> [Eradication] -> [Recovery] -> [Post-Mortem]
```

1. **Containment**:
   - Revoke compromised API keys immediately via Supabase/Razorpay dashboards.
   - Force session termination in Supabase Auth if user tokens are compromised.
   - Disable affected API endpoints or Edge Functions.
2. **Eradication**:
   - Patch vulnerability in code or RLS policy.
   - Deploy backend fixes to Supabase environment.
   - Re-build Android release binary with updated credentials.
3. **Recovery**:
   - Verify environment stability with automated tests.
   - Re-enable services and monitor logs.
4. **Post-Mortem**:
   - Write Incident Root Cause Analysis (RCA).
   - Update security checklists and automated regression tests.
