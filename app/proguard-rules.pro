# 叮咚记（TaskBrain）R8 / ProGuard 保护规则
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# 保留堆栈行号，方便后续崩溃诊断定位
-renamesourcefileattribute SourceFile

# Kotlinx Serialization 反射与序列化器保护
-keep,includedescriptorclasses class com.hemon.taskbrain.ai.** { *; }
-keep,includedescriptorclasses class com.hemon.taskbrain.data.** { *; }
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep,includedescriptorclasses class **$serializer { *; }
-keepclassmembers class * {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# Room 实体、DAO 与数据库实现类保护
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class com.hemon.taskbrain.data.local.** { *; }

# 提醒广播接收器、更新安装接收器与 FileProvider
-keep class com.hemon.taskbrain.reminder.** { *; }
-keep class com.hemon.taskbrain.util.UpdateInstallReceiver { *; }

# OkHttp / Okio / Coroutines 常见无害告警抑制
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn java.lang.invoke.**
