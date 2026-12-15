# Keep kotlinx.serialization generated serializers and descriptors
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.huseyindev.framesafe.data.model.**$$serializer { *; }
-keepclassmembers class com.huseyindev.framesafe.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.huseyindev.framesafe.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
