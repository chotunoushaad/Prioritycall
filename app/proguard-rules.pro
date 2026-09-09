# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified in the
# Android SDK tools proguard/proguard-android-optimize.txt

# ── Room ───────────────────────────────────────────────────────────────────────
# Keep Room-generated DAO implementations and TypeConverters
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep @androidx.room.TypeConverters class * { *; }
-dontwarn androidx.room.paging.**

# ── Kotlin Coroutines ──────────────────────────────────────────────────────────
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** { volatile <fields>; }

# ── Compose ────────────────────────────────────────────────────────────────────
# Compose itself is compatible with R8 full mode via the BOM — no rules needed.
# Keep lambda/function types used in @Composable functions.
-keep class androidx.compose.runtime.** { *; }

# ── Kotlin metadata ───────────────────────────────────────────────────────────
# Needed for reflection used by ViewModel factories
-keepattributes *Annotation*, InnerClasses
-keepattributes Signature, EnclosingMethod

# ── PriorityCall ──────────────────────────────────────────────────────────────
# Keep all Telecom service classes (instantiated by Android framework, not app)
-keep class com.prioritycall.telecom.** { *; }

# Keep entity classes intact — Room reflection reads field names
-keep class com.prioritycall.data.db.entity.** { *; }
