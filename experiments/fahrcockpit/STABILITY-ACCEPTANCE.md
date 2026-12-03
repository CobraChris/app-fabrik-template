# FahrCockpit stability acceptance: independent test levels

Baseline: signed v47, Navigation SDK 8.1.0, Android target API 37. The
previous v44/v46 fatal internal SDK UnsupportedOperationException is not
proven fixed merely by compilation or an accelerated JVM test.

## Automated, no billing / no secrets

DrivingReplayTest uses real production rule classes and 7,200 virtual
seconds, 720 synthetic GPS samples, 1,440 Saphe evidence samples, 7,200
Spotify seek/progress samples and 120 radio-button cycles. Separate tests
cover 120 foreground interruptions, lost button releases, diagnostic
redaction and provider/request-budget policies. It runs under existing
Gradle testDebugUnitTest in both standard and Google-only CI. No route,
GPS hardware, Spotify app, Saphe app, Android emulator, actual navigation
rendering, process death or Google SDK callbacks are exercised by this test.

## Real SDK runtime gate: NOT RUN

Google Simulator.simulateLocationsAlongExistingRoute requires a calculated
Navigator route; simulateLocationsAlongNewRoute calculates one. A true
SDK-guided runtime soak therefore needs a valid provisioned restricted
key, terms/permissions, a compatible Android device, and a route within
the existing approved cost/quota policy. Do not copy the user's local
key to GitHub or change the request budget, enable paid services, or make
repeated paid route requests for QA without separate approval.
Source: https://developers.google.com/maps/documentation/navigation/android-sdk/reference/com/google/android/libraries/navigation/Simulator

Acceptance: at least 120 real minutes of uninterrupted foreground active
guidance, no fatal Java/native crash or ANR, responsive map and guidance,
correct media and Saphe behavior. The v47 diagnostic duration is evidence
of reported active state only, not proof of responsiveness. Normal user
journeys can supply this evidence; no dedicated test drive is required.
Keep real Samsung HCI import separate: successful synthetic H4 parsing
does not establish that the OEM provides an accessible full HCI report.

## Recovery assessment

Current Android Activity state saves destination fields for recreation.
An uncaught SDK exception kills the process; this is not reliable crash
recovery. Never swallow a fatal exception or continue on the damaged
process. Candidate design (not implemented): offer explicit resume after
restart using a minimal local pending-route checkpoint with expiration,
clear on arrival/cancel, distinguish crash from normal exit, no background
launch, no automatic new billable route. User must be able to decline;
consider safe stop and external Maps as an independent fallback. Validate
restart, stale checkpoint, cancellation, quota, and privacy before release.

No changes to production code, package version, permissions, signing,
billing or published v47 in this PR.

## Next stabilization candidate (not released)

- Recovery: one private destination checkpoint after successful SDK start, expires after 12h for offering, only latest matching fatal Android process exit. Explicit accept fills destination form; only the existing Route berechnen action can request navigation. Cancel/arrival/replacement/finish clear checkpoint; no background launch, no automatic retry. Android exit history may be absent; no offer in that case. Real process death/rotation and Samsung UI remain NOT RUN.
- SDK trace: last 24 fixed enum boundary events with relative process times, included in filtered crash diagnostics. Correlation is not causal proof. No route details or exception messages.
- Radio diagnosis: direct import first, separate short preparation instructions and last filtered report available in memory until activity destruction. No HCI privilege bypass, file path assumption or new permissions. Samsung full export remains NOT RUN.
- Release checklist: exact candidate standard and Google-only unit tests/lint/build; review changed permissions/network/billing/signing and no feature regressions; previous signed cert continuity; explicit protected release approval; record real SDK/device evidence separately. No stable claim until actual 120-minute run, no automatic route retry. A signed beta may be approved only with unverified runtime limitations stated.

- Direct share: new isolated exported ZIP-only ACTION_SEND activity, temporary read grant and content URI required, explicit local processing tap. No navigation launch, activity result data, persistent grant, broad storage permission or outbound sharing. Actual Samsung share MIME and grant behavior NOT RUN; document picker remains available. Review exported receiver and malformed intent handling before any signed release.

## Combined v48 candidate

The persistent filtered diagnosis screen from PR #158 supersedes the simpler ZIP-only activity; one share receiver only. No raw file retention, explicit confirmation and URI grant verification, private filtered result with delete action. Recovery and SDK trace from PR #161 retained. Emulator boot previously failed before application assertions (run 46985117169); combined candidate must be checked again. Runtime SDK route soak remains NOT RUN. No published release or signing request.

Emulator run 47084840904 built both APKs but did not execute assertions: AVD `radio-ci` not found. Configure explicit shared AVD/user directory and validate discovery before launch; all existing smoke assertions remain mandatory. No production code change.

Run 47090601407 reached the native Android consent dialog, but exact mixed-case button label lookup timed out; the test now requires the same consent label case-insensitively and the native enabled clickable positive-button resource ID. No assertion about parsing, privacy, URI grant or persistence removed. The previous ordinary build failed on Maven HTTP 429; fresh exact-source checks required. No runtime application code changes in this correction.

Run 47099589554: consent and imported DOWN/UP reached; mandatory confirmed-channel assertion failed. Exact comparison identified a malformed synthetic cross-app fixture: its L2CAP Connection Response declared 16 ACL payload bytes but provided only 15 (one status byte missing); existing parser unit fixture has the correct 21-byte H4 record. Copy that exact response, add fixture length validation and assert decoded XML report has two confirmed events and zero unconfirmed. No production parser/application change; all consent, privacy and persistence checks retained.
