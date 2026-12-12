-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class app.craftanything.calmfeed.model.**$$serializer { *; }
-keepclassmembers class app.craftanything.calmfeed.model.** {
    *** Companion;
}
-keepclasseswithmembers class app.craftanything.calmfeed.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class app.craftanything.calmfeed.widget.CalmFeedWidgetProvider { *; }
-keep class com.android.billingclient.** { *; }
-keep class com.android.vending.billing.** { *; }
