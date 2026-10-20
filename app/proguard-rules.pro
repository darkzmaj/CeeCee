# JNI bridge to the Rust core
-keep class app.cuki.core.Native { native <methods>; *; }
# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-keepclassmembers @kotlinx.serialization.Serializable class ** { *** Companion; *** INSTANCE; kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class app.cuki.data.**$$serializer { *; }
-keepclassmembers class app.cuki.data.** { *** Companion; }
