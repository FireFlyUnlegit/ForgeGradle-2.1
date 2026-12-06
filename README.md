ForgeGradle
===========

Minecraft mod development framework used by Forge and FML for the gradle build system.

This repository is a fork of [CCBlueX/ForgeGradle](https://github.com/CCBlueX/ForgeGradle)
(branch `FG_2.1`) that keeps ForgeGradle 2.1 usable on modern JDKs (Java 17+) and modern
Gradle versions, and publishes it through [JitPack](https://jitpack.io) so that a mod
project can consume it without a local `mavenLocal()` installation.

Published artifact
------------------

```
com.github.FireFlyUnlegit:ForgeGradle-2.1:<tag>
```

JitPack builds the tagged commit on demand: <https://jitpack.io/#FireFlyUnlegit/ForgeGradle-2.1>

Usage
-----

`settings.gradle`:

```gradle
pluginManagement {
    repositories {
        maven {
            url = "https://jitpack.io"
            content { includeGroup "com.github.FireFlyUnlegit" }
        }
        gradlePluginPortal()
        maven { url = "https://maven.minecraftforge.net/" }
        maven { url = "https://repo.spongepowered.org/repository/maven-public/" }
    }
    resolutionStrategy {
        eachPlugin {
            switch (requested.id.id) {
                case "net.minecraftforge.gradle.forge":
                    useModule("com.github.FireFlyUnlegit:ForgeGradle-2.1:2.1")
                    break
                case "org.spongepowered.mixin":
                    useModule("com.github.xcfrg:mixingradle:0.6-SNAPSHOT")
                    break
            }
        }
    }
}
```

`build.gradle`:

```gradle
plugins {
    id "net.minecraftforge.gradle.forge"
}
```

Nothing else is required: the plugin jar and all of its dependencies are fetched from
JitPack, so the build works on a machine that has never seen this repository.

Building locally
----------------

```bash
./gradlew publishToMavenLocal
```

installs `net.minecraftforge.gradle:ForgeGradle:2.1` into `~/.m2/repository`, which is
handy when you want to test a local change against a mod project that still resolves
ForgeGradle from `mavenLocal()`.
