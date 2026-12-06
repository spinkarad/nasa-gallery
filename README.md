<br />
<div align="center">
  
<img src="logo3.webp" alt="Logo" width="250" height="250">

<h3 align="center">Nasa Gallery</h3>
</div>
<br />

## About The Project

Nasa Gallery is a sample android app to prove new concepts a try 3rd party libraries.
The app consumes [nasa apod api](https://github.com/nasa/apod-api)

### Tech stack

* Entirely written in [Kotlin](https://kotlinlang.org/).
* UI completely written in [Jetpack Compose](https://developer.android.com/jetpack/compose).
* Uses [Kotlin Coroutines](https://kotlinlang.org/docs/reference/coroutines/coroutines-guide.html)
  throughout.
* [Retrofit & OkHttp](https://github.com/square/retrofit) to construct the REST APIs and paging
  network data.
* Uses [Koin](https://insert-koin.io/) for dependency injection
* [Coil](https://coil-kt.github.io/coil/) for loading images from network.
* Navigation is handled by [Voyager](https://github.com/adrielcafe/voyager)

### Building locally

Use JDK 17 and install Android SDK Platform 37.1. The project uses
Gradle 9.9.3, Android Gradle Plugin 9.5.3 with built-in Kotlin, and Kotlin 2.4.21.
Configure the SDK location in an untracked `local.properties` file or through
`ANDROID_HOME`.

```shell
./gradlew assembleDebug testDebugUnitTest lintDebug
```

Dependency and plugin versions are centralized in `gradle/libs.versions.toml`.
Compose library versions, including Material 3, follow the Compose BOM.
Koin annotations are processed by the Koin compiler plugin. Kotlin stays on
2.4.21 because Koin compiler plugin 1.2.3 fails during code generation on Kotlin
2.5.0. Voyager uses its latest stable release, 1.0.1; the newer Kotlin/Compose
versioned releases are marked as prereleases upstream.

### Screens

The app has two screens. Home screen displays list of image (or video) thumbnails.
When user clicks on any of them the Detail screen is shown, which contains extensive
description of the image.

<p align="middle">
  <img src="/screenshots/home_screen.png" width="370" />
  <img src="/screenshots/detail_screen.png" width="370" />
</p>
