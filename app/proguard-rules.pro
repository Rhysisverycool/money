# Keep Room entities and DAOs
-keep class com.snapledger.ai.data.local.** { *; }

# Keep Google Play Billing
-keep class com.android.billingclient.** { *; }

# Keep ML Kit OCR
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
