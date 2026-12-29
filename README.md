# Cricket Chase

An offline cricket game as an Android library. Your app opens it with one line.

[![](https://jitpack.io/v/loyltworks/CricketGame.svg)](https://jitpack.io/#loyltworks/CricketGame)

## Add it to your app

**1.** In `settings.gradle.kts`, add JitPack:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

**2.** In `app/build.gradle.kts`, add the library:

```kotlin
dependencies {
    implementation("com.github.loyltworks:CricketGame:v1.0.1")
}
```

**3.** Open the game:

```kotlin
import com.loyltworks.cricketgame.CricketGame

binding.buttonPlay.setOnClickListener {
    CricketGame.start(this)               // in an activity
    // CricketGame.start(requireContext()) // in a fragment
}
```

You do not need to change your manifest or theme.

## Your app needs

- minSdk 24 or higher
- compileSdk 34 or higher
- Android Gradle Plugin 8.1 or higher
- Kotlin 1.9 or higher

## Folders

- `cricketgame` - the library
- `demo` - a small app that checks the library. Its MainActivity opens the game.

## Release a new version

1. Push your changes to GitHub.
2. On GitHub, create a new release with a new tag, for example `v1.0.2`.
3. Use the new number in your app.
