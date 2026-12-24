# Preserve @Keep annotated Firestore models and serialization fields
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers @androidx.annotation.Keep class * { *; }

# Keep Nova Builder Firestore data models
-keep class com.example.data.model.** { *; }

# Moshi reflection & Kotlin metadata
-keepclassmembers class kotlin.Metadata {
    public <methods>;
}
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class com.example.data.github.** { *; }

# Retrofit
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Exceptions,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Preserve line numbers for Crash/Play Console stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
