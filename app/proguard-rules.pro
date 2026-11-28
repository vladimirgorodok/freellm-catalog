# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class co.freellm.freeaikeys.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class co.freellm.freeaikeys.**$$serializer { *; }
