# Keep Room entities & DAOs
-keep class com.boardradar.app.data.local.** { *; }

# Keep kotlinx.serialization DTOs
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.boardradar.app.data.remote.**$$serializer { *; }
-keepclassmembers class com.boardradar.app.data.remote.** {
    *** Companion;
}
-keepclasseswithmembers class com.boardradar.app.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.boardradar.app.data.repository.**$$serializer { *; }
-keepclassmembers class com.boardradar.app.data.repository.** {
    *** Companion;
}

# Retrofit / OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
