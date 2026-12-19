# TODO — Ideas de LinuxHelm

Lista de funcionalidades propuestas, **ordenadas por prioridad** (mi recomendación:
de arriba abajo: primero lo rápido y visible, después lo grande). Cada una indica
encaje con el proyecto, riesgos y cómo se implementaría siguiendo la arquitectura
actual (`ui/compose` solo pinta, toda la lógica va a `ui/ulxLib`, textos en
`ulxLang`, tests de los parsers en `commonTest`).

---

## 1. Asociaciones por defecto ("¿qué app abre qué?") ⭐ prioridad

**Estado:** propuesta → probada y **descartada** (prototipo revertido,17-dic-2026) ·
**Esfuerzo:** bajo · **Riesgo:** bajo

Gestor de aplicaciones predeterminadas: elegir qué programa abre cada tipo de
archivo (`.docx`, `.pdf`, `.png`…) y cada tipo de enlace/protocolo.

- Comando: `xdg-mime default <handler> <mime>` (sin raíz).
- Lectura de `~/.config/mimeapps.list` y `/usr/share/applications/mimeinfo.cache`
  para listar los candidatos reales (los `.desktop` que declaran soportar ese MIME).
- Lógica en un nuevo `ulxLib/ulxMime.kt` con parsers puros + tests
  (patrón de `ulxSysInfo.kt` / `UlxSysInfoTest`).
- Pantalla nueva (añadir valor al enum `Pantalla`) o sección dentro de
  Configuración; textos en los 4 idiomas.

**Por qué primero:** es la más rápida de hacer, la más visible para el usuario y
no toca nada destructivo.

---

## 2. Instalador de paquetes (fase a fase) ⭐ el grande

**Estado:** pendiente · **Esfuerzo:** alto · **Riesgo:** medio

Buscador/instalador unificado: repos nativos de la distro + Flatpak + Snap + AUR
en una sola caja de búsqueda.

### Fase 2a — Buscador e instalador nativo + Flatpak/Snap

- Ampliar `detectPackageManager()` con `flatpak` y `snap` en el PATH.
- Nueva pantalla **"Paquetes"**; lógica en un nuevo `ulxLib/ulxPackageManager.kt`
  (**no** en la pantalla: no repetir la excepción ya anotada en `ScreenInfo.kt`).
- Búsqueda por origen (`apt search`, `dnf search`, `pacman -Ss`, `zypper search`,
  `flatpak search`, `snap find`) con parsers puros y tests.
- **Todo instalado en terminal, con el comando a la vista** y el `sudo` del usuario
  (reutilizar `ulxScripts.kt` / `openScriptInTerminal()`). Nunca nada en silencio.
- `flatpak install --user` cuando se pueda (sin raíz).

### Fase 2b — Flatpak/Snap ausentes

- Si no están instalados: botón "Instalar flatpak/snap" con el comando de la distro
  vía `pkexec`, ya montado en el mecanismo actual.

### Fase 2c — AUR

- Búsqueda por la **RPC pública** de AUR (`aur.archlinux.org/rpc.php`, HTTP GET,
  sin dependencias): solo mostrar paquetes.
- Instalar **solo** si hay helper (`yay`/`paru`) en el PATH; si no, botón "Cómo
  instalar yay/paru" que abra la wiki. **Nunca** `curl | sh` ni instalar un helper
  por nuestra cuenta (decisión de seguridad del usuario).
- Opcional después: mostrar el `PKGBUILD` antes de instalar.

### Fase 2d (opcional) — Mis paquetes

- Lista de paquetes instalados por origen, con desinstalar.

**Riesgos:** las salidas de los gestores cambian entre versiones (parsers con
tests); coste de UI real (enum `Pantalla` + i18n en 4 idiomas); no parsear nada
que no podamos testear.

---

## 3. Panel de servicios systemd

**Estado:** pendiente → **aplazado por el usuario a la siguiente versión** (19-dic-2026) ·
**Esfuerzo:** medio · **Riesgo:** bajo

Se valoró para esta versión y se descartó a favor de cerrar lo demás. Lo que se
sabe de la evaluación, por si se retoma:

- La parte **solo lectura** no necesita raíz: `systemctl list-units --type=service
  --all --no-legend --plain`, `systemctl --failed` y `systemctl --user …`. Con el
  patrón de parsers puros + tests ya usado en `ulxSysInfo.kt`/`ulxDesktop.kt`,
  sería esfuerzo **bajo**.
- Las acciones sí: unidades de **usuario** directo; unidades de **sistema** con
  `pkexec` + confirmación (mecanismo ya montado en la pantalla Lanzadores).
- El parser de unidades fallidas lo aprovecharía además el **#6 «Vigilante»**.
- Alternativa descartada: instalar una app existente de GitHub desde la pantalla
  3apps (p. ej. `mfat/systemd-pilot`, GPL-3, o `plrigaux/sysd-manager`). Se valora
  como complemento, no como sustituto: es la interfaz de otro, la mayoría son TUI
  o Python y no todas traen un asset instalable en sus releases.

- Arrancar/parar/habilitar/deshabilitar unidades: `systemctl --user` (sin raíz)
  y de sistema vía `pkexec`.
- Pestaña de unidades **fallidas** (`systemctl --failed`).
- Encaja perfecto con la identidad "panel de utilidades del sistema" y usa el
  mecanismo de terminal ya existente.

---

## 4. Auditor de permisos (solo lectura + informe)

**Estado:** pendiente · **Esfuerzo:** medio · **Riesgo:** bajo (es un escaneo de
solo lectura)

- Escaneo de SUID/SGID inusuales, ficheros world-writable, ownership
  incoherente en `/opt` y `$HOME` (extensión natural de `ulxFixDiskOwnership`).
- Informe de hallazgos con botón "Arreglar" por hallazgo → `pkexec` + confirmación.
- Separado del tema de asociaciones: esto es **permisos de ficheros**, no de apps.

---

## 5. Gestor de lanzadores `.desktop` (unificar `ulxDotDesktopCreator`)

**Estado:** **implementado** (pantalla **Lanzadores** en el rail) · **Esfuerzo:** medio · **Riesgo:** bajo

- Listado de los `.desktop` de `/usr/share/applications`, `/usr/local/share/applications`,
  `~/.local/share/applications` y exportaciones de Flatpak (el usuario manda sobre el
  sistema, como la propia escritoria), con buscador por nombre/comando/id.
- Cada fila muestra el **icono** del acceso: `X-Icon-Path=` si el `.desktop` lo trae
  (ruta literal al fichero, p. ej. JetBrains), si no `Icon=` resuelto con el orden del
  escritorio —**tema activo** (config de GTK/KDE) → `hicolor` → resto de temas— en los
  directorios XDG (PNG y SVG rasterizado con skia a 128 px, vectores y tamaños grandes
  primero); si falta el tema activo se sigue con el siguiente, y si no hay icono en
  ningún sitio, la inicial del nombre.
- Editar `Name`, `Comment`, `Exec`, `Icon` y `Categories` reescribiendo **solo** esas
  claves de `[Desktop Entry]` (resto del fichero intacto); el usuario escribe directo y lo
  del sistema con `pkexec` (un solo diálogo de contraseña).
- Borrar el acceso directo (nunca la app a la que apunta): usuario directo, sistema con
  `pkexec` + aviso previo.
- **Crear** sigue delegado en la herramienta de serie `ulxDotDesktopCreator` (botón de la
  propia pantalla que la lanza sin terminal). Si la herramienta no está desplegada, el
  botón muestra el aviso **"No se encontró la herramienta de creación"** (probado:
  se implementó primero en Kotlin y el usuario prefirió volver a lanzar la tool).
- Lógica en `ulxLib/ulxDesktop.kt` (parsers puros con tests en `UlxDesktopTest`), UI en
  `ScreenLanzadores.kt`.

---

## 6. "Vigilante" programado (monitor en segundo plano)

**Estado:** pendiente · **Esfuerzo:** medio-alto · **Riesgo:** bajo

- Chequeo periódico en segundo plano de lo que ya se sabe medir: salud de
  discos, montajes en solo-lectura, unidades systemd failed, espacio bajo.
- Reutiliza `quickCheck()` de `ScreenInfo.kt` casi tal cual (moverlo antes a
  `ulxLib` para poder usarlo fuera de la pantalla).
- Aviso dentro de la app cuando algo cambie.

---

## Decisiones pendientes (antes de empezar)

- [x] ¿Cuál hacemos primero? → probamos **1 — asociaciones por defecto**: descartado por el
      usuario (revertido); después **5 — gestor de lanzadores `.desktop`**: implementado
- [x] ¿El panel de systemd entra en esta versión? → **no**: el usuario lo aplaza a la
      siguiente (19-dic-2026)
- [ ] ¿La de paquetes va como pantalla nueva en el rail o como sección dentro de Información?
- [ ] ¿El "Vigilante" es una pantalla o un estado en la pantalla principal?
- [ ] ¿Movemos de una vez `ScreenInfo.kt` a `ulxLib` (la excepción anotada en el README)
      o lo dejamos para cuando cada pantalla lo necesite?
