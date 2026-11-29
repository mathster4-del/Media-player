# ProGuard / R8 rules for OmniPlay (AndroidX Media3 + Jellyfin FFmpeg Decoder)

# Preserve Media3 reflection-loaded extension renderers & extractors
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.decoder.** { *; }
-keep class androidx.media3.extractor.** { *; }
-keep class androidx.media3.session.** { *; }
-keep class androidx.media3.ui.** { *; }

# Keep FFmpeg audio decoder JNI bindings and native entry points
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keep class org.jellyfin.media3.decoder.ffmpeg.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep FfmpegAudioRenderer constructor discovered via reflection by DefaultRenderersFactory
-keepclassmembers class androidx.media3.decoder.ffmpeg.FfmpegAudioRenderer {
    public <init>(...);
}
-keepclassmembers class androidx.media3.decoder.ffmpeg.FfmpegLibrary {
    public static boolean isAvailable();
    public static java.lang.String getVersion();
    public static boolean supportsFormat(java.lang.String);
}

# Keep Media3 MediaSourceFactory implementations loaded dynamically
-keepclassmembers class androidx.media3.exoplayer.hls.HlsMediaSource$Factory {
    public <init>(androidx.media3.datasource.DataSource$Factory);
}
-keepclassmembers class androidx.media3.exoplayer.dash.DashMediaSource$Factory {
    public <init>(androidx.media3.datasource.DataSource$Factory);
}
-keepclassmembers class androidx.media3.exoplayer.rtsp.RtspMediaSource$Factory {
    public <init>();
}

# Keep PlaybackService and Activities
-keep class com.universal.player.PlaybackService { *; }
-keep class com.universal.player.PlayerActivity { *; }
-keep class com.universal.player.MainActivity { *; }

# Suppress benign warnings from optional Media3 modules not included
-dontwarn androidx.media3.decoder.av1.**
-dontwarn androidx.media3.decoder.flac.**
-dontwarn androidx.media3.decoder.opus.**
-dontwarn androidx.media3.decoder.vp9.**
-dontwarn androidx.media3.decoder.midi.**
-dontwarn androidx.media3.exoplayer.smoothstreaming.**
-dontwarn org.checkerframework.**
