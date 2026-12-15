# Skeddy Main

Android companion app for the [Skeddy backend](https://github.com/TrembitaLogs/skeddy-backend). Drivers use this app to configure a search and review results. A separate [search client](https://github.com/TrembitaLogs/skeddy-mobile-search) runs on a dedicated device.

## Driver workflow

1. Sign in and set ride preferences in [Filters](app/src/main/java/com/skeddy/main/ui/filters/FiltersScreen.kt).
2. Start or stop the search and check device status on the [dashboard](app/src/main/java/com/skeddy/main/ui/dashboard/DashboardScreen.kt).
3. Review ride history in [Events](app/src/main/java/com/skeddy/main/ui/events/EventsScreen.kt).

## Code guide

The [Retrofit interface](app/src/main/java/com/skeddy/main/data/remote/SkeddyApi.kt) defines the API calls for account management, preferences, search control and ride history. The [dashboard view model](app/src/main/java/com/skeddy/main/ui/dashboard/DashboardViewModel.kt) connects search state to the Compose interface.

## Stack

Kotlin, Jetpack Compose, Material 3, Hilt, Retrofit and Firebase. See the [app build configuration](app/build.gradle.kts) for dependencies.
