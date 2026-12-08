# Analytics audit: AndroidClaw

## Scope and baseline

Audited from the fresh `main` clone before analytics implementation. AndroidClaw is a Kotlin Multiplatform Android app whose main user flow is onboarding, choosing an AI provider, and executing assistant commands. There are no account, login, paywall, checkout, purchase, subscription, or share flows in the inspected code.

## SDKs and initialization

- Firebase Analytics: dependency declared in `androidApp/build.gradle.kts` through the Firebase BoM `33.7.0`, but no `FirebaseAnalytics` instance or event calls existed at audit time.
- Firebase Crashlytics: dependency declared through the Firebase BoM `33.7.0`; initialization is in `androidApp/src/main/kotlin/com/androidclaw/app/AndroidClawApp.kt:27-73` via `FirebaseCrashlytics.getInstance()`.
- Google Services Gradle plugin: version `4.4.4`, applied conditionally in `androidApp/build.gradle.kts` only when `androidApp/google-services.json` exists.
- No PostHog or Amplitude references were found.
- The repository contains `androidApp/google-services.json.example`, but no real `google-services.json`; the real file is also ignored by `.gitignore`. Firebase runtime verification therefore requires the owner/developer's existing local Firebase configuration.

## Existing standard events at audit time

None found. No calls to Firebase Analytics, `logEvent`, `setUserId`, or `resetAnalyticsData` existed.

## Missing standard events and product-specific events at audit time

The following were missing: `app_opened`, `page_viewed`, `sign_up_started`, `sign_up_completed`, `sign_up_failed`, `login_completed`, `login_failed`, `onboarding_step_viewed`, `onboarding_completed`, `paywall_viewed`, `plan_selected`, `checkout_initiated`, `purchase_completed`, `purchase_failed`, `subscription_cancelled`, `core_action_started`, `core_action_completed`, `core_action_failed`, `feature_used`, `share_clicked`, `error_shown`, `api_error`, `permission_granted`, `permission_denied`, and `model_selected`.

The product has real paths for `app_opened`, `page_viewed`, onboarding steps/completion, runtime and special permission states, assistant-command lifecycle, provider/model selection, feature usage, user-visible errors, and API errors. It has no real paths for account, commerce, subscription, or share events, so those must not be fabricated.

## Identity, reset, and PII

- No authentication or user identity flow was found; consequently no user ID was being set or reset.
- No analytics payloads existed, so no analytics PII was observed. The app does process prompts, transcripts, contacts, notifications, and screen content in its product features; these must never be passed to analytics.
- Existing logs include prompt snippets and tool input snippets in shared code. Those are application logs, not analytics, but they should not be copied into event parameters.

## Ranked fix plan

1. Add one Android-only Firebase Analytics wrapper that emits allow-listed event names and enum/status parameters only, with safe failure when Firebase config is unavailable.
2. Emit app lifecycle, navigation, onboarding, provider selection, permission, assistant-command, user-visible error, and API error events at their real source paths.
3. Keep unavailable account/commerce/share events absent; add identity/reset hooks only when authentication exists, using an internal user ID rather than email.
4. Build and run the existing tests; verify Firebase DebugView/GA4 events on a configured device without sending prompts or other user content.

## Implementation status

The implementation in this branch follows the plan above. The event-to-source mapping and intentionally skipped events are included in the final section below after verification.

## Implemented event mapping

- `app_opened` -> `androidApp/src/main/kotlin/com/androidclaw/app/AndroidClawApp.kt:27`; the Firebase event mapping is centralized in `androidApp/src/main/kotlin/com/androidclaw/app/analytics/FirebaseAnalyticsTracker.kt:18`.
- `page_viewed`, `feature_used` -> `androidApp/src/main/kotlin/com/androidclaw/app/ui/navigation/AppNavigation.kt:37-43`; event mapping: `FirebaseAnalyticsTracker.kt:19,23`.
- `onboarding_step_viewed`, `onboarding_completed`, `model_selected` -> `androidApp/src/main/kotlin/com/androidclaw/app/ui/onboarding/OnboardingScreen.kt:39-40,102-113`; event mapping: `FirebaseAnalyticsTracker.kt:20-22`.
- `permission_granted`, `permission_denied` -> `androidApp/src/main/kotlin/com/androidclaw/app/MainActivity.kt:24-30,53-55`; event mapping: `FirebaseAnalyticsTracker.kt:25-26,29-40`.
- `core_action_started`, `core_action_completed`, `core_action_failed`, `error_shown`, `api_error` -> `androidApp/src/main/kotlin/com/androidclaw/app/ui/chat/ChatViewModel.kt:87-92,116-124,144-179`; event mapping: `FirebaseAnalyticsTracker.kt:43-47`.

## Intentionally skipped

`sign_up_started`, `sign_up_completed`, `sign_up_failed`, `login_completed`, `login_failed`, `paywall_viewed`, `plan_selected`, `checkout_initiated`, `purchase_completed`, `purchase_failed`, `subscription_cancelled`, and `share_clicked` remain unimplemented because AndroidClaw has no corresponding product flows. No analytics identity calls were added because there is no user-authentication source of an internal user ID; no email or other PII is used.

## Verification notes

The required Gradle verification and final diff review are recorded in `RESULT.md` and the pull request description. Firebase DebugView requires the owner's existing real Firebase configuration, which is not present in this clone.
