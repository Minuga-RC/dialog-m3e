# Security Policy

## Scope & Architecture

Dialog M3E is an **unofficial**, client-only Android application:

- All network requests go directly from the user's device to upstream service endpoints over HTTPS. There are no developer-operated proxy servers, telemetry pipelines, or analytics SDKs.
- Session credentials and cached dashboard responses are stored strictly inside Android app-private storage (`MODE_PRIVATE`) with `android:allowBackup="false"`.
- Payment card enrollment and management are intentionally excluded; users should manage saved cards exclusively through the official MyDialog application.
- Optional Biometric / Device PIN confirmation is available in **Settings → Security** before initiating payments.

## Reporting a Vulnerability

If you discover a security or privacy issue in this client:

1. **Do not** publish personal tokens, JWTs, phone numbers, NICs, or live account data in public issues or pull requests.
2. Please use GitHub's **Private Vulnerability Reporting** (Security Advisories) or contact the repository maintainer directly with reproduction steps.
3. For vulnerabilities in upstream Dialog Axiata PLC services or infrastructure, please report them directly to Dialog Axiata PLC through their official security channels rather than this repository.
