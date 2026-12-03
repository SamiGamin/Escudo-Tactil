<div align="center">
  <img src="assets/logo.svg" alt="Escudo Táctil Logo" width="110" />
  <h1>Escudo Táctil</h1>
  <p><strong>Bloqueador de pantalla táctil ligero y de código abierto para Android.</strong></p>
  <p>Sin anuncios, sin rastreadores y sin suscripciones. Pensado para evitar toques accidentales mientras se reproducen videos en YouTube u otras apps.</p>

 <p>
    <img src="https://github.com/SamiGamin/Escudo-Tactil/actions/workflows/ci.yml/badge.svg" alt="CI" />
    <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/Android-API_29+-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android API 29+" />
    <img src="https://img.shields.io/badge/Licencia-MIT-00E5FF?style=flat-square" alt="Licencia MIT" />
  </p>
</div>

---

## ¿Por qué existe Escudo Táctil?

El bloqueo nativo de reproductores como YouTube se desactiva con facilidad ante toques repetidos, y la mayoría de apps de bloqueo en tiendas oficiales muestran anuncios invasivos al desbloquear o cobran suscripciones por funciones básicas. **Escudo Táctil** resuelve esto con un enfoque minimalista, local y 100 % abierto.

## Características actuales (v1.0.0)

- **Activación en un toque:** Mosaico integrado en los **Ajustes Rápidos** (`TileService`) para blindar la pantalla sin salir del reproductor.
- **Desbloqueo anti-accidentes:** La pantalla permanece completamente limpia; al tocar aparece un candado discreto que exige mantener **un único dedo** de forma continua (configurable de 2 a 5 segundos). Si detecta múltiples dedos o arrastre, el progreso se reinicia automáticamente.
- **Soporte de pantalla completa real:** Cubre la zona de recorte de cámara (*notch/punch-hole*) tanto en vertical como en horizontal.
- **Ajustes en tiempo real:** Cambia la esquina del candado, el tiempo de desbloqueo o la opción de mantener la pantalla encendida sin reiniciar el servicio.
- **Privacidad total:** No solicita permiso de `INTERNET`. Todo ocurre localmente en el dispositivo.

## Arquitectura

Construida en **Kotlin** con **Jetpack Compose (Material 3)** bajo una arquitectura **MVVM** modular y liviana:

```text
com.samidev.escudotactil/
├── AplicacionEscudo.kt           # Inicialización de dependencias
├── MainActivity.kt               # Punto de entrada UI
├── datos/
│   └── RepositorioEscudo.kt      # Persistencia local + StateFlow
├── dominio/modelo/               # Modelos inmutables (ConfiguracionEscudo, EstadoPermisos)
├── overlay/
│   └── VistaEscudoTactil.kt      # Vista nativa en Canvas para captura de MotionEvent
├── servicio/
│   ├── MosaicoBloqueoTile.kt     # Quick Settings Tile
│   └── ServicioBloqueoTactil.kt  # ForegroundService + WindowManager
└── ui/                           # Pantallas, componentes, estado, tema y ViewModel
```

## Permisos utilizados

| **Permiso** | **Propósito** |
| --- | --- |
| `SYSTEM_ALERT_WINDOW` | Obligatorio. Dibuja la capa transparente que absorbe los toques sobre otras aplicaciones. |
| `FOREGROUND_SERVICE` / `SPECIAL_USE` | Mantiene activo el bloqueo en segundo plano mientras usas otra app. |
| `POST_NOTIFICATIONS` | Muestra la notificación discreta de estado mientras el escudo está activo (Android 13+). |

## Uso rápido

1. Instala el APK desde la sección de **Releases** o compila el proyecto.
2. Abre **Escudo Táctil** y concede los permisos indicados en la pantalla de inicio.
3. Baja tu barra de **Ajustes Rápidos**, toca editar y agrega el botón **Escudo Táctil**.
4. Abre tu video, toca el mosaico para bloquear y mantén presionado el candado cuando quieras retomar el control.

> **Nota para dispositivos Xiaomi / POCO (HyperOS / MIUI):** Entra a *Información de la app → Otros permisos* y activa **"Mostrar ventanas emergentes mientras se ejecuta en segundo plano"**, además de configurar *Ahorro de batería → Sin restricciones* para evitar que el sistema detenga el bloqueo desde el mosaico.

## Compilación local

Requisitos: **JDK 17** y **Android Studio** (o Gradle CLI).

```bash
git clone https://github.com/TU_USUARIO/EscudoTactil.git
cd EscudoTactil
./gradlew assembleDebug
```

El APK generado quedará en `app/build/outputs/apk/debug/app-debug.apk`.

## Hoja de ruta

Consulta las próximas funciones planificadas en [ROADMAP.md](https://github.com/SamiGamin/Escudo-Tactil/blob/master/ROADMAP.md).

## Contribuciones y Licencia

Los *Pull Requests* y reportes de *Issues* son bienvenidos. Este proyecto se distribuye bajo la licencia **MIT** — consulta el archivo `LICENSE` para más detalles.

Desarrollado por **SamiDev**.
