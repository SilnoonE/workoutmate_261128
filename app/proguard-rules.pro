# Keep Gson models & serialized fields
-keep class com.dietapp_1.dietapp2.WeightRecord { *; }
-keep class com.dietapp_1.dietapp2.WorkoutSet { *; }
-keep class com.dietapp_1.dietapp2.WorkoutEntry { *; }
-keep class com.dietapp_1.dietapp2.DailyBodyLog { *; }
-keep class com.dietapp_1.dietapp2.UserGoals { *; }
-keep class com.dietapp_1.dietapp2.BackupBundle { *; }
-keepattributes Signature
-keepattributes *Annotation*

# Keep MPAndroidChart classes
-keep class com.github.mikephil.charting.** { *; }
