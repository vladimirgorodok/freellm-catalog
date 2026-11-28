# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class co.freellm.freeaikeys.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class co.freellm.freeaikeys.**$$serializer { *; }

# Data model classes used by (de)serialization
-keep class co.freellm.freeaikeys.data.** { *; }

# Compose
-dontwarn androidx.compose.**
