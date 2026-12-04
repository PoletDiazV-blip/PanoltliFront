# 📜 Contrato de Arquitectura y Reglas del Proyecto Panoltli (Frontend Android)

## ⚠️ REGLA DE ORO (OBLIGATORIO)
**No romper la compilación.** Antes de dar por terminado cualquier cambio, se debe ejecutar `./gradlew assembleDebug` y verificar que diga `BUILD SUCCESSFUL`. Si falla, el cambio no es válido y debe revertirse.

## 🏗️ Arquitectura Global (Clean Architecture + MVVM)
- **Patrón:** Feature-based (cada feature es un módulo vertical).
- **Módulos principales:**
    - `feature_auth`: Login, Registro, OTP, Google Sign-In.
    - `feature_perfil`: Perfil de usuario, cambio de contraseña, logout.
    - `feature_historial`: Historial de traducciones (GET, DELETE).
    - `feature_diccionario`: Diccionario de señas (GET, búsqueda).
    - `feature_traductor`: Captura de cámara (foto/video) y envío al backend por WebSocket.
- **Navegación:** `MainActivity` usa `SessionViewModel` para decidir entre `AuthScreen` y `MainScreen` según el token. `MainScreen` tiene un `NavHost` con BottomBar (4 pestañas).
- **Inyección de Dependencias:** Hilt. Cada feature tiene su módulo (`ProfileModule`, `DictionaryModule`, `HistoryModule`, `AuthModule`).
- **Red REST:** Retrofit con `OkHttpClient` gestionado por Hilt en `core/network/NetworkModule.kt`. Incluye `AuthInterceptor` que inyecta el JWT.
- **Sesión:** `SessionViewModel` en `core/session` maneja `isLoggedIn`. `TokenManager` en `core/data` guarda el JWT en SharedPreferences.

## 🚨 Restricciones Estrictas (PROHIBIDO VIOLAR)
1. **CameraX:** Versión fijada en `1.4.2` en `app/build.gradle`. **No bajar de versión** (rompe compatibilidad con 16KB).
2. **OkHttp:** Se usa el BOM `4.12.0`. **No mezclar versiones** (causa `NoSuchMethodError`).
3. **AndroidManifest:** Los permisos (`INTERNET`, `CAMERA`) deben estar **fuera** de `<application>`. **No añadir `RECORD_AUDIO`** (el video es sin audio).
4. **WebSocket (Traductor):** El `TranslatorViewModel` debe enviar **fotos JPEG** (no videos MP4 completos) al backend. El backend (JavaCV) solo procesa imágenes. **No enviar archivos de video completos** (causa OOM y Broken Pipe).
5. **IPs Hardcodeadas:** Actualmente hay dos IPs distintas (`192.168.1.150` en `NetworkModule.kt` y `192.168.1.99` en `TranslatorViewModel.kt`). **Deben unificarse** en una sola fuente (BuildConfig o constante global). No crear nuevas IPs sin consultar.
6. **Manejo de Estado:** Usar `StateFlow` en los ViewModels. Los estados de carga/error deben manejarse explícitamente con `sealed interface` o `data class`.

## 🎯 Estado Actual del Proyecto (Features)
- **Auth:** Funcional (login, OTP, Google). Tiene un bug menor: `login()` pone `isTwoFactorActive = true` innecesariamente.
- **Perfil:** Funcional (GET `/users/me`, POST cambio de contraseña, Logout).
- **Historial:** Parcialmente funcional (GET `/history/me`, DELETE). **Falta:** integración automática con el Traductor (POST al crear traducción).
- **Diccionario:** Incompleto en UI. La API devuelve `videoUrl`, pero la pantalla solo muestra texto. **Falta:** renderizar video y aplicar debounce en la búsqueda.
- **Traductor:** En progreso. La cámara captura foto/video y guarda en galería (funciona). El WebSocket se conecta pero envía el archivo completo, lo que rompe el backend. **Falta:** enviar frames JPEG en streaming continuo (no archivos MP4) y unificar la IP.

## 🧹 Deudas Técnicas Conocidas (No bloquear, pero documentar)
1. **Traductor:** `TranslatorViewModel` instancia su propio `OkHttpClient` sin `AuthInterceptor`. El WebSocket viaja sin token (el backend actual lo permite en `/ws/**`, pero es una deuda de seguridad).
2. **Traductor:** `file.readBytes()` en videos grandes causa `OutOfMemoryError`.
3. **Diccionario:** `onSearchQueryChanged` no tiene debounce (dispara petición por cada letra).
4. **Auth:** `recoverPassword` y `resendOtp` son mocks/workarounds.
5. **Traductor:** `TranslatorRepositoryImpl` y `ProcessTranslationUseCase` existen pero no se usan (el ViewModel maneja el WebSocket directamente).

## 🛠️ Comandos Útiles
- Compilar: `./gradlew assembleDebug`
- Instalar: `./gradlew installDebug`
- Limpiar: `./gradlew clean`