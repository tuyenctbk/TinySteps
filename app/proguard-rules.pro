# TinySteps ProGuard / R8 Rules

# Keep line numbers & source files for readable Play Console crash traces
-keepattributes SourceFile,LineNumberTable

# Keep Room database & generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep Android manifest-declared widget & broadcast receivers
-keep class com.example.widget.TinyStepsWidgetProvider { *; }
-keep class com.example.reminder.DailyCheckInReceiver { *; }
-keep class com.example.reminder.DailyCheckInBootReceiver { *; }

# Keep Firebase AI & App Check reflection classes if any
-keepattributes Signature,*Annotation*
-dontwarn com.google.firebase.**
