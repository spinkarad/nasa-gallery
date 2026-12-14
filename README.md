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

The three layers use Clean Architecture dependency inversion:

```text
:ui ──→ :domain ←── :data
```

* `:domain` is a pure Kotlin/JVM module. It owns media models, repository contracts,
  feed state, failures, and use cases. Feed merging preserves unique entries in newest-first
  order; video source selection prefers HTTPS native playback over a safe external
  fallback. It also defines the APOD archive's first date. It has no dependency on
  UI, data, or Android.
* `:data` implements domain repository contracts. It owns networking, DTO mapping,
  HTML parsing, caching, date-window pagination, and its Koin bindings. It delegates
  feed merging and video source selection to domain. Repository results use domain
  models.
* `:ui` depends only on `:domain` among project modules. It owns screens, ViewModels,
  UI state, navigation, playback, and presentation resources.
* `:app` is the composition root. It includes the data and UI DI modules and owns
  application startup, the launcher manifest, and application assets.

ViewModels consume four domain use cases: `ObserveMediaFeed`, `RefreshGallery`,
`LoadNextPage`, and `GetMedia`. These use cases depend on the domain repository
interface; `:app` registers them in `UseCaseModule`, keeping DI out of domain.
`GetMedia` validates date-based IDs against the APOD archive's first date and
today in UTC before accessing the repository. Invalid dates return `NotFound`.
`RefreshGallery` reuses a successful refresh for five minutes unless called with
`force = true`. Refresh timestamps stay in memory with the repository and only
advance after a successful full refresh; pagination and failures do not extend
freshness. Both policies use an injected clock. Cross-layer behavior tests remain
in `:app`, where both UI and data are available.

Build and run local tests from the project root:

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
