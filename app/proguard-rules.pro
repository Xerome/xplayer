# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
-dontobfuscate

# mpv's Java layer is driven from native code: MPV.event / eventProperty / logMessage are
# JNI callbacks, and MPVNode's accessors unpack property values. R8 cannot see those
# references, so the package has to be kept whole. The library ships no consumer rules,
# and its package was never renamed with the rest of the app.
-keep class is.xyz.mpv.** { *; }

# Keep the app's own entry points.
-keep class xplayer.xerome.xr.** { *; }
-keepclassmembers class xplayer.xerome.xr.** { *; }
