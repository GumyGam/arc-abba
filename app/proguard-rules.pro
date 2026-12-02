# kotlinx.serialization keeps
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.gumygam.arcabba.**$$serializer { *; }
-keepclassmembers class com.gumygam.arcabba.** { *** Companion; }
-keepclasseswithmembers class com.gumygam.arcabba.** { kotlinx.serialization.KSerializer serializer(...); }
