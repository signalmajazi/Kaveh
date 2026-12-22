# Keep WebView JavaScript bridge boundaries if bridges are added later.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
