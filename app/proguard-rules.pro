# Add project specific ProGuard rules here.
# Keep Room database classes, entities, DAOs, and generated implementations
-keep class * extends androidx.room.RoomDatabase {
    *;
}
-keep @androidx.room.Entity class * {
    *;
}
-keep @androidx.room.Dao interface * {
    *;
}
-keep @androidx.room.Dao class * {
    *;
}
-keep class * implements androidx.room.RoomDatabase {
    *;
}
-keepclassmembers class * {
    @androidx.room.TypeConverter *;
}
-dontwarn androidx.room.paging.**
