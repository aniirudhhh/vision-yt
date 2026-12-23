# Preserve generic signatures, annotations & metadata for serialization/reflection
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# App data models (kotlinx.serialization + JSON persistence)
-keep class com.nuvioyt.app.data.** { *; }
-keep,includedescriptorclasses class com.nuvioyt.app.**$$serializer { *; }
-keepclassmembers class kotlinx.serialization.json.** { *; }

# Keep Android components
-keep public class com.nuvioyt.app.MainActivity { *; }
-keep public class com.nuvioyt.app.NuvioYTApp { *; }
-keep public class com.nuvioyt.app.player.PlaybackService { *; }

# WorkManager creates its generated Room database through reflection at startup.
-keep class androidx.work.impl.WorkDatabase_Impl { public <init>(); }

# NewPipeExtractor + Rhino JS engine (cipher / n-param deobfuscation uses reflection)
-keep class org.schabi.newpipe.** { *; }
-keep class org.mozilla.** { *; }
-keep class com.grack.nanojson.** { *; }
-keep class org.jsoup.** { *; }
-dontwarn org.mozilla.**
-dontwarn org.schabi.newpipe.**
-dontwarn org.jsoup.**
-dontwarn javax.annotation.**
-dontwarn java.lang.invoke.**
-dontwarn java.nio.file.**

# OkHttp optional TLS providers
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Media3 / ExoPlayer
-keep class androidx.media3.session.** { *; }
-keep class androidx.media3.exoplayer.dash.** { *; }
-keep class androidx.media3.exoplayer.hls.** { *; }
-dontwarn androidx.media3.**

# Coil / Haze / Hugeicons
-dontwarn coil3.**
-dontwarn dev.chrisbanes.haze.**
-dontwarn me.rerere.hugeicons.**

# Sentry
-keepattributes LineNumberTable,SourceFile
-renamesourcefileattribute SourceFile
-dontwarn io.sentry.**
