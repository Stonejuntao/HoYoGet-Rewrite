# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Shizuku
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }

# 保留 JSON 模型（org.json 反射较少，这里主要是防 R8 裁剪静态字段）
-keep class com.stonejuntao.hoyoget.core.** { *; }

# ZXing
-keep class com.google.zxing.** { *; }
# Shizuku 用户服务：由 Shizuku 在特权进程中按类名反射实例化，必须保留类名与构造器
-keep class com.stonejuntao.hoyoget.adb.ShellUserService { <init>(); *; }
-keep interface com.stonejuntao.hoyoget.adb.IShellService { *; }
-keep class com.stonejuntao.hoyoget.adb.IShellService$Stub { *; }
-keep class com.stonejuntao.hoyoget.adb.IShellService$Default { *; }

# JS 桥（WebView 通过反射调用 @JavascriptInterface 方法）
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
