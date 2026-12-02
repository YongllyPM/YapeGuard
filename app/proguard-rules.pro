-keep class com.yapeguard.data.** { *; }
-keep class com.yapeguard.service.** { *; }
-keep class com.yapeguard.security.** { *; }

-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable

-keep public class * extends java.lang.Exception

-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
