# Cricket Chase – use the folder without JitPack

The easy way is JitPack: see the README.md in the main folder. This page is for copying the folder.

## 1. Add the library to your project

1. Copy the whole `cricketgame` folder into your project, next to your `app` folder.
2. `settings.gradle.kts`

   ```kotlin
   include(":cricketgame")
   ```

3. `build.gradle.kts` of the project (the top one). Use the same version as your
   `com.android.application` plugin.

   ```kotlin
   plugins {
       id("com.android.library") version "9.1.1" apply false
   }
   ```

4. `app/build.gradle.kts`

   ```kotlin
   dependencies {
       implementation(project(":cricketgame"))
   }
   ```

5. Choose **File > Sync Project with Gradle Files**.

## 2. Open the game

```kotlin
import com.loyltworks.cricketgame.CricketGame

// In an activity
binding.buttonPlay.setOnClickListener {
    CricketGame.start(this)
}

// In a fragment
binding.buttonPlay.setOnClickListener {
    CricketGame.start(requireContext())
}
```

You do not need to add anything to your manifest or theme.

## Your app needs

| | |
| --- | --- |
| minSdk | 24 or higher |
| compileSdk | 36 or higher |
| AndroidX | yes |

### Projects with Android Gradle Plugin 8

Version 9 has Kotlin built in and version 8 does not. Make these changes in
`cricketgame/build.gradle.kts`:

```kotlin
plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    compileSdk = 36   // instead of the compileSdk { ... } block

    kotlinOptions {
        jvmTarget = "11"
    }
}
```

## AAR file instead of the folder

1. Run `gradlew :cricketgame:assembleRelease`.
2. The file is `cricketgame/build/outputs/aar/cricketgame-release.aar`. Copy it to `app/libs`.
3. An AAR file does not know its dependencies. So copy all `implementation` lines from
   `cricketgame/build.gradle.kts` into your app too:

   ```kotlin
   implementation(files("libs/cricketgame-release.aar"))
   // ... and the lines from cricketgame/build.gradle.kts
   ```

The folder is easier, because Gradle adds the dependencies for you.
