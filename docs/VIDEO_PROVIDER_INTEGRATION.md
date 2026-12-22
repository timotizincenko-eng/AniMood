# Video provider integration

AniMood currently has an AniList metadata catalog and a Media3 player for direct user-supplied HTTPS media URLs.

## Provider integration status

No third-party video provider is enabled by default. A provider must explicitly authorize:
- use of its API from AniMood;
- display/embedding of its player in a third-party Android app;
- the territories, titles, and languages offered;
- any required branding, attribution, authentication, and usage limits.

Do not infer permission from a public website or an undocumented endpoint.

## Adapter contract

Implement `AuthorizedVideoProvider` in `AuthorizedVideoProvider.kt` only after approval. Its implementation should:
1. Request episode metadata using the provider's documented API.
2. Create a playback session using the documented endpoint.
3. Return either a direct HTTPS stream URL or an approved HTTPS embedded-player URL.
4. Handle expired sessions and provider errors without logging credentials or playback tokens.

Private API credentials must not be stored in the Android APK. If the provider requires a secret key, requests must go through a backend controlled by the app owner.

## Playback

- Direct MP4/HLS media URLs can be handed to the existing Media3 player.
- Approved embedded player pages can be displayed by `EmbeddedProviderPlayer`.
- The embedded player is HTTPS-only and blocks mixed content and non-HTTPS top-level navigation.

## AniVibe

AniMood includes a user-triggered email draft requesting partner integration details. Until written permission and official API documentation are obtained, there is no AniVibe API adapter and no AniVibe playback session is requested.

## Build

The GitHub Actions workflow `.github/workflows/android-build.yml` builds a debug APK on pushes and pull requests. A successful CI run and physical-device playback test are still required before release.
