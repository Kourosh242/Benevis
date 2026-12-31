# Benevis ProGuard rules.
# The sherpa-onnx Kotlin API uses JNI; keep its classes and native methods.
-keep class com.k2fsa.sherpa.onnx.** { *; }
-keepclasseswithmembers class com.k2fsa.sherpa.onnx.** {
    native <methods>;
}
