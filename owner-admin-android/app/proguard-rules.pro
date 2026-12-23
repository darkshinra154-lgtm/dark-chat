# Keep org.json and OkHttp reflection classes safe if minification is enabled later
-keepattributes *Annotation*
-keep class com.digitalchat.admin.data.** { *; }
