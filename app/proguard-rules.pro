# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Strip verbose and debug logging in release builds while preserving warning/error logs for diagnostics
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
}

# Gson reflection safety for release (R8 minified) builds
-keepattributes Signature
-keepattributes *Annotation*
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class io.github.opensourceit.bhagavadgita.data.local.MetadataChapterJson { *; }
-keep class io.github.opensourceit.bhagavadgita.data.local.MetadataTranslationJson { *; }
-keep class io.github.opensourceit.bhagavadgita.data.local.CommonVersesJson { *; }
-keep class io.github.opensourceit.bhagavadgita.data.local.CommonVerseRecord { *; }
-keep class io.github.opensourceit.bhagavadgita.data.local.LanguageContentJson { *; }
-keep class io.github.opensourceit.bhagavadgita.data.local.LanguageVerseRecord { *; }
-keep class io.github.opensourceit.bhagavadgita.core.common.UpodghatFile { *; }
-keep class io.github.opensourceit.bhagavadgita.core.common.UpodghatSection { *; }
-keep class io.github.opensourceit.bhagavadgita.core.common.JournalBackupPayload { *; }
-keep class io.github.opensourceit.bhagavadgita.core.common.UserPreferencesBackup { *; }
-keep class io.github.opensourceit.bhagavadgita.data.local.entities.NoteEntity { *; }
-keep class io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity { *; }
-keep class io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkEntity { *; }
-keep class io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkCollectionEntity { *; }
-keep class io.github.opensourceit.bhagavadgita.data.local.entities.ReadingHistoryEntity { *; }
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken