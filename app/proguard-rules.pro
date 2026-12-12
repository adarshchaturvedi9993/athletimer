# Enable tighter R8 class repackaging and access modification for smaller DEX size
-repackageclasses
-allowaccessmodification

# Keep source file names and line numbers so release stack traces stay readable
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve generic signatures, enclosing methods, inner classes, and runtime annotations
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# Room entities, DAOs, and Database implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.luckydev.athletimer.data.local.** { *; }

# Google Mobile Ads (AdMob) & User Messaging Platform (UMP)
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.ads.** { public *; }
-keep class com.google.android.gms.ads.nativead.** { *; }
-keep class com.google.android.ump.** { *; }
-keep class com.luckydev.athletimer.ads.** { *; }

# Android Health Connect
-keep class androidx.health.connect.client.** { *; }
-keep class androidx.health.platform.client.** { *; }
-keep class com.luckydev.athletimer.health.** { *; }

# Google Play Services Location
-keep class com.google.android.gms.location.** { *; }
-keep class com.google.android.gms.common.** { *; }

# All AppWidgetProvider classes & widget catalog
-keep class * extends android.appwidget.AppWidgetProvider { public *; }
-keep class com.luckydev.athletimer.widget.** { *; }

# Kotlin Coroutines
-keep class kotlin.coroutines.Continuation { *; }
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# MapLibre Native Android SDK & GeoJSON
-keep class org.maplibre.android.** { *; }
-dontwarn org.maplibre.android.**
-keep class org.maplibre.geojson.** { *; }
-dontwarn org.maplibre.geojson.**
-keep class com.mapbox.geojson.** { *; }
-dontwarn com.mapbox.geojson.**
-keepclasseswithmembernames class * {
    native <methods>;
}
