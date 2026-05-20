# Add project specific ProGuard rules here.
-keep class com.madhusiri.app.data.model.** { *; }
-keepclassmembers class com.madhusiri.app.data.model.** { *; }

# Firebase
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }

# MPAndroidChart
-keep class com.github.mikephil.charting.** { *; }

# Kotlin coroutines
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}
