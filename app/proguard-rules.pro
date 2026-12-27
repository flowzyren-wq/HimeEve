# Gson reflects over the API models and persisted favorite data.
-keep class com.himeeve.app.models.** { *; }
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod

# Keep Retrofit service method annotations and generic signatures.
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault
