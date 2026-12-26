# Keep kotlinx.serialization attributes required by R8 Full Mode (AGP 8.8+)
-keepattributes *Annotation*, InnerClasses, Signature, RuntimeVisibleAnnotations
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserve @Serializable Companion factories and generated $$serializer classes across all packages
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepnames class <2>$$serializer {
    static <2>$$serializer INSTANCE;
}

-keep,includedescriptorclasses class com.huseyindev.framesafe.data.**$$serializer { *; }
-keepclassmembers class com.huseyindev.framesafe.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.huseyindev.framesafe.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserve @Serializable enum entries and @SerialName annotations under R8 Full Mode
-keepclassmembers enum com.huseyindev.framesafe.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Strip debug-only Jetpack Compose Layout Inspector sourceInformation & Perfetto trace strings in Release
-assumenosideeffects class androidx.compose.runtime.ComposerKt {
    static void sourceInformation(androidx.compose.runtime.Composer, java.lang.String);
    static void sourceInformationMarkerStart(androidx.compose.runtime.Composer, int, java.lang.String);
    static void sourceInformationMarkerEnd(androidx.compose.runtime.Composer);
    static void traceEventStart(int, int, int, java.lang.String);
    static void traceEventStart(int, java.lang.String);
    static void traceEventEnd();
}
