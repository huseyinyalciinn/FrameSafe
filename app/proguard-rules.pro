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
