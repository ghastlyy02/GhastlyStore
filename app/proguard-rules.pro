# Правила ProGuard/R8 для релизной сборки GhastlyStore.
#
# Release собирается с включённой минификацией: это заметно уменьшает
# размер APK и количество методов, поэтому ART тратит меньше времени
# на верификацию и прокрутка не дёргает кадры.

# Собственный код приложения не переименовываем: имена экранов и
# стектрейсы в CrashLog остаются читаемыми.
-keep class com.ghastlystore.app.** { *; }
-keepnames class com.ghastlystore.app.** { *; }

# Kotlin-метаданные и корутины.
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
-dontwarn kotlinx.coroutines.**

# Compose: правила поставляются вместе с androidx.compose.runtime,
# здесь только страховка от удаления критичных методов.
-dontwarn androidx.compose.**

# Coil (загрузка аватарок и обложек).
-dontwarn coil.**
-dontwarn okio.**
-dontwarn okhttp3.**

# Media3 / ExoPlayer (встроенный видеоплеер).
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# JSON и сетевой слой работают через org.json и HttpURLConnection —
# рефлексии нет, поэтому дополнительных keep-правил не требуется.
