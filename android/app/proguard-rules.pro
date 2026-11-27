# Keep LUDO MASTER PRO domain, audio, and Compose runtime classes safe under R8
-keep class com.ludomaster.pro.** { *; }

# Preserve R$raw identifiers looked up dynamically by SoundManager
-keepclassmembers class com.ludomaster.pro.R$raw {
    public static <fields>;
}

# Preserve enums used for local persistence serialization
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
