# ProGuard / R8 rules for Wasm (Production Release)

# Preserve generic signatures, annotations, and inner classes for Compose & Room
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# AndroidX Room
-keep class * extends androidx.room.RoomDatabase
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class com.mrdartsidetm.wasm.data.*_Impl { *; }
-dontwarn androidx.room.paging.**

# Data Models & Entities
-keep class com.mrdartsidetm.wasm.data.** { *; }

# Jetpack Compose runtime & Material 3 (allow R8 to tree-shake unused material-icons-extended!)
-dontwarn androidx.compose.**

# Kotlin Coroutines & Metadata
-keep class kotlin.Metadata { *; }
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# Jetpack DataStore Preferences
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**

# AndroidX / Media / Graphics safety
-keep class androidx.graphics.shapes.** { *; }

# General R8 optimization safety
-dontwarn **
-ignorewarnings
