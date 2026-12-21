# CameraX, Compose y Lifecycle incluyen sus propias reglas (consumer rules).
-keep class com.stampcam.app.stamp.** { *; }

# Anotaciones que algunas librerías referencian pero no se necesitan en tiempo de ejecución.
-dontwarn javax.annotation.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.checkerframework.**
-dontwarn com.google.auto.value.**
