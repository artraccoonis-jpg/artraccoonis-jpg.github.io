-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class io.github.artraccoonis.studio.**$$serializer { *; }
-keepclassmembers class io.github.artraccoonis.studio.** {
    *** Companion;
}
-keepclasseswithmembers class io.github.artraccoonis.studio.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontwarn org.slf4j.**
