# Keep stack traces and Kotlin/Firestore/Serialization metadata intact
-dontobfuscate
-keepattributes Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable,*Annotation*

# App data models (used by Firestore toObject/reflection)
-keep class com.example.data.model.** { *; }

# MediaPipe Pose Landmarker JNI callbacks & protobuf messages
-keep class com.google.mediapipe.** { *; }
-keep class com.google.protobuf.** { *; }

# Firebase Auth / Firestore / AI Logic / App Check
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.** { *; }

# Silence harmless optional desktop/test warnings from transitive libs
-dontwarn com.google.errorprone.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn io.grpc.**
-dontwarn io.perfmark.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn com.google.mediapipe.proto.**
