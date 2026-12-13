-keep class com.keydesk.launcher.shizuku.RecentsCleanerService { *; }
-keep class com.keydesk.launcher.shizuku.RecentsParser { *; }
-keep class com.keydesk.launcher.shizuku.RecentsParser$* { *; }
-keep class com.keydesk.launcher.shizuku.IRecentsCleanerService { *; }
-keep class com.keydesk.launcher.shizuku.IRecentsCleanerService$* { *; }
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }

-keepattributes *Annotation*, InnerClasses
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep <fields>;
    @androidx.annotation.Keep <methods>;
    @androidx.annotation.Keep <init>(...);
}

-dontnote kotlinx.serialization.SerializationKt
-keep class com.keydesk.launcher.data.** { *; }
-keepclassmembers enum com.keydesk.launcher.data.** { *; }
-keep,includedescriptorclasses class com.keydesk.launcher.data.**$$serializer { *; }
-keepclassmembers class com.keydesk.launcher.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.keydesk.launcher.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
