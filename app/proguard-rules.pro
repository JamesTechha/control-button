# Règles ProGuard pour RescueBubble
-keepattributes *Annotation*
-keepclassmembers class * {
    public <init>(...);
}
