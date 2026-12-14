<div align="center">
  <img src="logo3.webp" alt="NASA Gallery logo" width="160" height="160" />
  <h1>NASA Gallery</h1>
  <p>An Android app for browsing NASA's Astronomy Picture of the Day, built with Kotlin and Jetpack Compose.</p>
</div>

## Screenshots

| Gallery | Image detail | Video playback |
| :---: | :---: | :---: |
| <img src="screenshots/gallery-2026-12-08.png" alt="Dark gallery with daily space images and video entries" width="260" /> | <img src="screenshots/image-detail-2026-12-08.png" alt="Andromeda image detail with its explanation and links" width="260" /> | <img src="screenshots/video-detail-2026-12-08.png" alt="Native video detail with a single play or pause control" width="260" /> |

## Architecture

```text
:ui ──→ :domain ←── :data
```

* `:ui`: Screens, ViewModels, navigation, and playback.
* `:domain`: Pure Kotlin models, repository contracts, business rules, and use cases.
* `:data`: Networking, mapping, caching, and pagination.
* `:app`: Application startup and DI wiring.

Build and test from the project root:

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :data:testDebugUnitTest :domain:test :ui:lintDebug
```

## Tech stack

* Entirely written in [Kotlin](https://kotlinlang.org/).
* UI completely written in [Jetpack Compose](https://developer.android.com/jetpack/compose).
* Uses [Kotlin Coroutines](https://kotlinlang.org/docs/reference/coroutines/coroutines-guide.html)
  throughout.
* [Retrofit & OkHttp](https://github.com/square/retrofit) to construct the REST APIs and paging
  network data.
* Uses [Koin](https://insert-koin.io/) for dependency injection
* [Coil](https://coil-kt.github.io/coil/) for loading images from network.
* Navigation is handled by [Jetpack Navigation 3](https://developer.android.com/guide/navigation/navigation-3)

Data comes from NASA's APOD archive. See the [NASA API guide](https://api.nasa.gov/assets/files/apod/APOD-APIs-and-RSS-info.pdf).
