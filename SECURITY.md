# Security Policy

## Supported Versions

Security fixes land on the latest release line only. Older versions do not
receive backported patches.

| Version | Supported |
| ------- | --------- |
| 1.0.x   | ✅ |
| < 1.0.0 | ❌ |

Always update to the newest release before reporting a security issue.

## Reporting a Vulnerability

**Do not report security vulnerabilities through public issues.**

Please report security issues privately through GitHub Security Advisories on
the Quark repository maintained by [Manoj Pundir](https://github.com/realmanojpundir).

Please include:

- Type of issue (for example: credential exposure, path traversal, injection).
- Full paths of the source files involved.
- The affected tag, branch, or commit.
- Any configuration required to reproduce the issue.
- Step-by-step reproduction instructions.
- Proof-of-concept or exploit code, if available.
- Impact, including how an attacker might exploit it.

Please do not disclose the issue publicly until a fix has shipped.

## Verifying Release APKs

Verify a downloaded release APK with the Android SDK build tools:

```bash
apksigner verify --print-certs app-github-universal-release.apk
```

Official release certificate SHA-256 fingerprint:

```text
1255650574ae598b843d7c12515621bd80faba99075681fa712496c370d2d843
```

Only trust APKs signed with this fingerprint and published through official Quark
release channels by [Manoj Pundir](https://github.com/realmanojpundir).
