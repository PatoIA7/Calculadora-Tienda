# Add project specific ProGuard rules here.
# Keep Room database entities and DAOs
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
