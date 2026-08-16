# kotlinx.serialization — keep generated serializers for @Serializable classes.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.cloudwave.android.**$$serializer { *; }
-keepclassmembers class com.cloudwave.android.** {
    *** Companion;
}
-keepclasseswithmembers class com.cloudwave.android.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit. The `<1>` back-reference is only legal after the -if that binds it;
# without the -if line R8 rejects the rule outright.
-keepattributes Signature, RuntimeVisibleAnnotations, AnnotationDefault
-if interface * { @retrofit2.http.* <methods>; }
-keep,allowobfuscation interface <1>
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# Retrofit resolves suspend functions' return types through generic signatures,
# so the DTOs they name must survive with their type parameters intact.
-keep class com.cloudwave.android.data.remote.dto.** { *; }

# OkHttp
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Media3 reflectively instantiates renderers and extractors.
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
