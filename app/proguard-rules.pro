# Keep Kotlin Coroutines & DataStore safely minified without warnings
-dontwarn kotlinx.coroutines.**
-dontwarn androidx.datastore.**

# Strip verbose Android log debug calls in release builds for smaller DEX size
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
