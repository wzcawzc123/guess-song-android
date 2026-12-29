# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.xune.guesssong.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.xune.guesssong.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.xune.guesssong.**$$serializer { *; }
