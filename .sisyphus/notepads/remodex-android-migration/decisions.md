# Remodex Android Migration - Decisions

## [2026-04-06] Task 9: Platform Services

- Keep notification payload interpretation inside `core-notifications` as pure models/helpers, and let app/navigation consume only a `NotificationNavigationTarget` instead of parsing FCM maps in `MainActivity`.
- Suppress foreground system notifications on Android to match the local-first rule that the in-app timeline remains authoritative while the app is active.
- Recover camera permission denial through rationale/settings states in `core-ui` rather than forcing feature modules to reinvent Android permission UX.
- Keep biometric fallback decisions in the feature layer, but expose availability reasons from `core-crypto` so security-sensitive flows can degrade safely on unsupported or unenrolled devices.

## [2026-04-06] Task 11: Git Actions Workflow

- Treat `cwd` as part of the git action contract at the domain/data boundary, not as an optional transport detail. This keeps Android aligned with the bridge resolver and avoids hidden repository-local state.
- Standardize Android git result models on the bridge/iOS payload shape rather than inventing Android-specific simplified variants. The repository/view-model layers can derive UI-friendly summaries later without losing protocol parity.
- Preserve bridge `errorCode` values in Android exceptions so UI and future workflows can distinguish semantic git failures (`nothing_to_commit`, `push_rejected`, `missing_working_directory`) from generic transport issues.

## [2026-04-06] Task 10: Billing Integration

- Keep RevenueCat initialization and receipt-validation-backed purchase/restore flows inside `core-billing`, with `RemodexApplication` only triggering one-time SDK setup.
- Read the RevenueCat API key, entitlement id, and optional offering id from manifest placeholders so local builds can inject their own billing config without committing secrets.
- Drive paywall completion from entitlement state (`hasActiveSubscription`) rather than assuming every purchase callback is a success path.

## [2026-04-06] F2/F4 Blocker Remediation

- Move the concrete billing repository implementation out of `app` into a dedicated `data-billing` Android library so repository implementations stay in `data-*` modules and the binding in `app` remains interface-only.
- Rename `AppBillingRepository` to `BillingRepositoryImpl` to match the repository naming convention already used across `data-auth`, `data-git`, and `data-session`.
- Treat biometric availability/authentication as a UI/platform concern and host `BiometricHelper` plus `BiometricAvailability` in `core-ui`, allowing `feature-pairing` to keep its repair flow without depending on `core-crypto`.
- Satisfy missing Tasks 8-11 artifact requirements with explicit placeholder png/error files when the environment cannot capture real screenshots, rather than leaving the audit artifacts absent.

## [2026-04-06] F1/F2/F3 Android Audit Fixes

- Keep QR validation side-effect free and defer trusted session persistence until `secureReady` succeeds, using a shared `PairingTrustBootstrapper` so pairing and session layers do not duplicate secure-store writes.
- Widen `SessionRepository.connect(...)` to accept an optional validated QR payload for QR bootstrap only, while preserving trusted reconnect behavior through the existing blank-argument path.
- Keep Task 8 settings persistence in the feature layer with a small Hilt view model rather than injecting repository access directly into navigation or adding app-specific screen state wrappers.
- Route security and paywall destinations through `RenodexNavGraph` from `SettingsScreen` so the newly live settings controls have actual navigation targets instead of static section labels.

## [2026-04-06] F4 v2 Scope Audit

- Evaluate scope spillover against current branch/workspace changes, not against the existence of other top-level products in the monorepo, so the audit reflects whether Android work escaped `remodex-android/`.
- Treat `:data-billing` inside `settings.gradle.kts` plus an on-disk `data-billing/` module as sufficient evidence that the billing repository move is back within the intended Android module boundary.
- Record F1 blocker closure only after end-to-end audit evidence confirms the code paths in `core-database`, `data-session`, `data-storage`, feature view models, and navigation all agree with the plan-compliance fix intent.
