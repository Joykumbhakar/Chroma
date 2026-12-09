# Add project specific ProGuard rules here.

# Keep model & data classes for Gson, Kotlin Serialization, and Firebase Firestore serialization
-keep class com.chroma.studio.model.** { *; }
-keep class com.chroma.studio.data.CommunityWork { *; }
-keep class com.chroma.studio.data.UserProfile { *; }
-keep class com.chroma.studio.data.AppUpdateRelease { *; }
-keep class com.chroma.studio.data.AppUpdateRelease$* { *; }
-keep class com.chroma.studio.data.TrendingConfig { *; }
-keep class com.chroma.studio.data.SavedAccount { *; }
-keep class com.chroma.studio.data.PendingStoryLikeAction { *; }
-keep class com.chroma.studio.data.WorkspacePayloadDto { *; }
-keep class com.chroma.studio.data.WorkspaceFxDto { *; }
-keep class com.chroma.studio.data.WallpaperConfig { *; }
-keep class com.chroma.studio.data.PendingOfflineFlashPayload { *; }
-keep class com.chroma.studio.data.StoryTemplate* { *; }
-keep class com.chroma.studio.data.PendingStoryTemplateHandoff { *; }
-keep class com.chroma.studio.data.PendingVideoTemplateHandoff { *; }
-keep class com.chroma.studio.data.CompressedTemplatePayload { *; }
-keep class com.chroma.studio.data.CatalogMusicTrack { *; }
-keep class com.chroma.studio.data.MusicLyricLine { *; }
-keep class com.chroma.studio.data.AttachedMusicSelection { *; }
-keep class com.chroma.studio.data.ProVerificationRequest { *; }
-keep class com.chroma.studio.data.ProBadgePriceTier { *; }
-keep class com.chroma.studio.chat.data.** { *; }
-keep class com.chroma.studio.sticker.** { *; }
-keep class com.chroma.studio.webrtc.CallModel { *; }
-keep class com.chroma.studio.webrtc.IceCandidateModel { *; }

# Gson TypeToken & generic signatures (required under R8 full mode)
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keepclassmembers class * extends com.google.gson.reflect.TypeToken { *; }
-keep,allowobfuscation,allowshrinking @com.google.gson.annotations.JsonAdapter class *

# Keep @Serializable & Kotlinx Serialization companion serializers
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod, SourceFile, LineNumberTable
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
    @kotlinx.serialization.Serializable <methods>;
}
-keepclassmembers class **$Companion {
    *** serializer(...);
}
-keep,includedescriptorclasses class com.chroma.studio.**$$serializer { *; }

# Ktor + Supabase
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-keep class io.github.jan.supabase.** { *; }
-dontwarn io.github.jan.supabase.**

# RxFFmpeg JNI native bridge
-keep class io.microshow.rxffmpeg.** { *; }
-dontwarn io.microshow.rxffmpeg.**

# WebRTC JNI and native classes
-keep class org.webrtc.** { *; }
-dontwarn org.webrtc.**

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# MLKit Selfie Segmentation
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**

# WorkManager
-keepclassmembers class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keepclassmembers class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# OkHttp / Gson / Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.slf4j.**
