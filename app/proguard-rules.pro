# Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.example.deepseekbalance.data.remote.** { *; }

# Gson
-keepclassmembers class com.example.deepseekbalance.data.remote.** {
    <fields>;
}
