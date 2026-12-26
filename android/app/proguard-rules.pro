# Preserva metadados necessários ao kotlinx.serialization e metadados de classes internas
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.AnnotationsKt
-dontwarn kotlinx.coroutines.**

# Keep Kotlinx Serialization runtime helpers
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserva todas as classes @Serializable de core e app (inclui subclasses sealed de CombatDomainEvent,
# MoveTarget e ActionTarget sem @SerialName, cujo discriminador JSON "type" usa o nome completo da classe)
-keep,includedescriptorclasses @kotlinx.serialization.Serializable class br.com.ressonancia.** { *; }
-keep,includedescriptorclasses class br.com.ressonancia.**$$serializer { *; }
-keepclassmembers class br.com.ressonancia.** {
    *** Companion;
    *** INSTANCE;
}
-keepclasseswithmembers class br.com.ressonancia.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserva nomes e constantes de enums do projeto usados na serialização e logs
-keepclassmembers enum br.com.ressonancia.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserva contratos do Google Play Billing em builds release com R8
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.android.billingclient.**
