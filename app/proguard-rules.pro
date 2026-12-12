-keep class com.keydesk.launcher.shizuku.RecentsCleanerService { *; }
-keep class com.keydesk.launcher.shizuku.IRecentsCleanerService { *; }
-keep class com.keydesk.launcher.shizuku.IRecentsCleanerService$* { *; }
-keep class rikka.shizuku.** { *; }

-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.keydesk.launcher.data.**$$serializer { *; }
-keepclassmembers class com.keydesk.launcher.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.keydesk.launcher.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
