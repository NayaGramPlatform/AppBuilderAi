# Preserve @Keep annotated Firestore models and serialization fields
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers @androidx.annotation.Keep class * { *; }

# Keep Nova Builder data, remote build & security models
-keep class com.example.data.model.** { *; }
-keep class com.example.data.remote.** { *; }
-keepclassmembers class com.example.data.security.** { *; }

# Moshi reflection & Kotlin metadata
-keepclassmembers class kotlin.Metadata {
    public <methods>;
}
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class com.example.data.github.** { *; }

# Retrofit & OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Exceptions,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Credential Manager & Google Identity Services (Google Sign-In)
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class com.google.android.gms.auth.** { *; }
-keep class com.google.android.gms.common.api.** { *; }

# Firebase & App Check runtime reflection safety
-keep class com.google.firebase.** { *; }
-dontwarn com.google.errorprone.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# WebView JavaScript bridge methods (Live Preview console forwarding)
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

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

# Preserve line numbers for Crash/Play Console stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
