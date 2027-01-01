# kotlinx.serialization（官方推荐规则）
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-dontnote kotlinx.serialization.SerializationKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# 项目内所有 @Serializable 类（含私有内部类：PreviewClient.ItunesEnvelope 等）
-keepclasseswithmembers class com.xune.guesssong.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.xune.guesssong.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.xune.guesssong.**$$serializer { *; }
# enum 序列化 values/valueOf
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
