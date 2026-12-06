# This app has very little code of its own to shrink (minification is off
# by default in app/build.gradle.kts, so this file currently does nothing)
# — the real logic lives in the bundled index.html. If isMinifyEnabled is
# ever turned on, this rule is required: it stops Android from deleting
# AndroidBridge's methods, which the web page calls by name.
-keepclassmembers class com.ros70.carmaintenance.MainActivity$AndroidBridge {
    public *;
}
