```markdown
# Roadmap — Escudo Táctil

Plan de evolución pública del proyecto. Las prioridades pueden ajustarse según las pruebas en uso real y las sugerencias de la comunidad.

---

## v1.0.0 — Base funcional (Actual)

* [x] Arquitectura modular MVVM con Kotlin, Jetpack Compose y Material 3.
* [x] Escudo táctil en `Canvas` con filtro multi-toque (cancela ante mano abierta o arrastre).
* [x] Activación rápida desde mosaico en Ajustes Rápidos (`TileService`).
* [x] Configuración persistente en tiempo real (esquina del candado, duración de 2–5 s y pantalla siempre encendida).
* [x] Panel de verificación de permisos (superposición, notificaciones y batería).
* [x] Ícono adaptativo minimalista + soporte monocromo Android 13+.

---

## v1.1.0 — Blindaje físico y gestos avanzados

* [ ] **Servicio de Accesibilidad opcional (`AccessibilityService`):** Bloqueo de botones físicos de volumen (`Vol+` / `Vol-`) para evitar cambios bruscos de sonido o silencio accidental.
* [ ] **Métodos de desbloqueo alternativos:**
  * Secuencia de dos esquinas opuestas en menos de 2 segundos.
  * Combinación física opcional (`Vol+` y `Vol-` simultáneos).
* [ ] **Modo bolsillo / solo audio:** Capa negra sólida con brillo mínimo para escuchar música o cuentos sin toques ni consumo de pantalla OLED.
* [ ] **Retroalimentación háptica suave** al completar el desbloqueo.

---

## v1.2.0 — Gestión de tiempo saludable

* [ ] **Temporizador de cierre suave:** Perfiles rápidos (5, 10, 15 o 30 min) configurables antes de activar el escudo.
* [ ] **Atenuación progresiva:** Oscurecimiento gradual en los últimos 30 segundos antes de finalizar el tiempo.
* [ ] **Pausa automática de reproducción:** Solicitud temporal de foco de audio (`AudioManager`) al terminar el temporizador para pausar YouTube u otros reproductores de forma limpia.

---

## v1.3.0 — Pulido y distribución abierta

* [ ] **CI/CD con GitHub Actions:** Compilación automática, validación de lint y publicación de APKs firmados en GitHub Releases.
* [ ] **Soporte multilenguaje:** Recursos `strings.xml` en Español e Inglés.
* [ ] **Diagnóstico para capas OEM:** Accesos directos específicos para permisos en segundo plano de HyperOS/MIUI, One UI y ColorOS.
* [ ] **Publicación en F-Droid / IzzyOnDroid** (metadatos reproducibles).