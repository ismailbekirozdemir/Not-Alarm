# General Java / Kotlin attributes
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# kotlinx.serialization models (DirectBootAlarmMirror & LocalBackupManager)
-keepclassmembers class com.notalarm.app.** {
    *** Companion;
}
-keep @kotlinx.serialization.Serializable class com.notalarm.app.** {
    *;
}
-keepclassmembers @kotlinx.serialization.Serializable class com.notalarm.app.** {
    *;
}

# Room entities and database
-keep class com.notalarm.app.core.database.entity.** { *; }
-keep class * extends androidx.room.RoomDatabase
