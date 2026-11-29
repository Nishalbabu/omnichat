# Keep Room database and entity classes if accessed via reflection
-keep class com.omnichat.app.data.local.** { *; }

# Keep TDLib JNI bridge and TdApi object/update classes intact under R8
-keep class org.drinkless.tdlib.** { *; }
-keep class io.github.tdlibandroid.** { *; }
