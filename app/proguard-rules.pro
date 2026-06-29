# Keep WebView
-keepclassmembers class android.webkit.WebView {
    public *;
}

# Hilt/Dagger
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# Compose
-keep class androidx.compose.** { *; }

# Keep our app models
-keep class com.ezsearch.browser.data.model.** { *; }
-keep class com.ezsearch.browser.data.local.entity.** { *; }
