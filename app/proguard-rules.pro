# Add project specific ProGuard rules here.

# TDLib JNI entry points (also shipped as consumer rules by the AAR)
-keep class org.drinkless.tdlib.** { *; }
-dontwarn org.drinkless.tdlib.**
