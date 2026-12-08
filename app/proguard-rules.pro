# Preserve generic type and annotation metadata used by Gson and Retrofit.
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Gson serializes these models by their declared field names. Keep fields stable
# while allowing R8 to optimize unrelated application code.
-keep class it.halimeo.app.network.** { *; }
-keep class it.halimeo.app.data.** { *; }

# Components instantiated by Android through manifest declarations.
-keep class it.halimeo.app.MainActivity { *; }
-keep class it.halimeo.app.SpecialDateReminderReceiver { *; }
-keep class it.halimeo.app.UpdateNotificationReceiver { *; }
