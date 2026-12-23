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

# Nova Builder data, build & remote API models
-keep class com.example.data.build.** { *; }
-keepclassmembers class com.example.data.model.** { *; }
-keepclassmembers class com.example.data.security.** { *; }

# Credential Manager & Google Identity Services (Google Sign-In)
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Firebase & App Check runtime reflection safety
-keep class com.google.firebase.** { *; }
-dontwarn com.google.errorprone.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Serializable models
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    !static !transient <fields>;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
