> ### [Documentation in English](README_EN.md)

<div align="center">
  <img src="shared/src/commonMain/composeResources/drawable/logo.png" alt="Logo de Linux Helm" width="180">
</div>

# LinuxHelm

**LinuxHelm** es una aplicación de escritorio para Linux construida con **Kotlin** y
**Compose Multiplatform**. Funciona como un panel de utilidades del sistema: muestra
información del equipo (gestor de paquetes, discos y su estado de salud), permite
**añadir y ejecutar scripts** desde una interfaz gráfica e incluye de serie tres
herramientas del sistema: `ulxCheckDirtyDrives` (repara particiones NTFS "dirty"
dejadas por Windows), `ulxFixDiskOwnership` (corrige discos montados con propietario
`root:root`) y `ulxTarGzInstaller` (instalador gráfico de aplicaciones `.tar.gz`
en `/opt/`, que se lanza sin terminal).

- Multiidioma: **English**, **Español**, **中文**, **Português** (inglés por defecto).
- Tema **claro** y **oscuro**, con persistencia entre sesiones.
- Los scripts y ajustes se guardan en SQLite (`~/.config/ulx/LinuxHelm/lh.db`), así que
  sobreviven a reinicios.
- **Escala de interfaz** ajustable (100–200%) para pantallas HiDPI, aplicada en vivo y
  persistida.

---

## Índice

- [Características](#características)
- [Requisitos](#requisitos)
- [Compilar y ejecutar](#compilar-y-ejecutar)
- [Cómo usar la aplicación](#cómo-usar-la-aplicación)
- [Herramientas incluidas](#herramientas-incluidas)
- [Apartado técnico](#apartado-técnico)
- [Estructura del proyecto](#estructura-del-proyecto)
- [Mapa de módulos](#mapa-de-módulos)
- [Tests](#tests)

---

## Características

| Pantalla | Qué ofrece |
|---|---|
| **Principal** | Menú de acceso con el logo de la app. |
| **Información** | Gestor de paquetes detectado (con enlace a su wiki), lista de discos con tamaño, uso y estado de salud (comprobación rápida y profunda) y ficha **Equipo** (CPU, RAM, temperaturas, uptime, kernel, distribución y escritorio). |
| **Lanzadores** | Gestor de accesos directos `.desktop`: lista los del usuario y del sistema (con buscador y con el **icono** de cada acceso), edita nombre/comentario/comando/icono/categorías y borra (con `pkexec` cuando toca); **Crear** lanza la herramienta incluida `ulxDotDesktopCreator`. |
| **Apps** | Apps de terceros desde GitHub: consulta la última release de un repositorio, instala su `.AppImage` en `~/.config/ulx/LinuxHelm/3apps/` con barra de progreso y lo lanza, actualiza o **elimina** desde la propia pantalla. Lleva aviso de que son apps de terceros, **aviso legal** con la licencia de cada programa y botón de eliminar con confirmación. El catálogo se edita a mano en `ulxCatalogo3Apps.kt`. |
| **Herramientas** | Lanzador de scripts: añade `.sh`, `.jar`, `.py`, `.AppImage`, binarios… y ejecútalos en terminal —o directamente, sin terminal, en apps gráficas (GUI). |
| **Configuración** | Selector de idioma, tema (claro/oscuro) y escala de interfaz (100–200%), guardados al instante. |

Detalles útiles:

- **Los scripts no se mueven ni se copian**: solo se guarda la ruta que elegiste.
- Al ejecutar se abre una **terminal real** del escritorio: puedes responder prompts,
  escribir la contraseña de `sudo` y ver la salida en vivo.
- La terminal **se queda abierta al terminar** ("Pulsa una tecla para cerrar") para que
  puedas leer el resultado, y avisa si el script salió con error.
- Las **apps gráficas (GUI)** pueden marcarse **sin terminal** (checkbox al añadirlas, o
  `"terminal": false` en el `metadata.json` de una herramienta de serie): se lanzan
  directas, sin ventana, y la app te avisa si ni siquiera arrancan.
- La app detecta si un script **ya no existe** o **no tiene permiso de ejecución (+x)**
  y te avisa antes de que falle.
- Las herramientas incluidas de serie **no se pueden borrar** desde la interfaz.

---

## Requisitos

**Para usar la app** (Linux):

- Cualquier escritorio con un emulador de terminal instalado
  (`gnome-terminal`, `konsole`, `xfce4-terminal`, `kitty`, `xterm`…; se prueba primero
  `x-terminal-emulator`, el estándar de Debian/Ubuntu).
- `lsblk` (de `util-linux`, ya viene en casi todas las distros) para la pantalla de
  Información.
- Opcional, para la comprobación **profunda** de discos: `pkexec` (policykit) y las
  herramientas del sistema de archivos correspondientes (`e2fsprogs`, `ntfs-3g`,
  `dosfstools`, `btrfs-progs`).
- Para la herramienta incluida `ulxCheckDirtyDrives`: paquete **`ntfs-3g`**
  (`sudo apt install ntfs-3g`).
- Para la herramienta incluida `ulxTarGzInstaller`: **`tar`** (GNU tar) y **`pkexec`**
  (policykit), de serie en todo escritorio Linux.
- Opcional, para el diálogo nativo de selección de archivo: **`kdialog`** (KDE) o
  **`zenity`** (GNOME y otros). Si no hay ninguno, se usa el diálogo incluido en la app.

**Para compilar desde el código**:

- JDK 17 o superior (el plugin de toolchains de Gradle lo resuelve automáticamente si
  falta).
- No hace falta instalar Kotlin ni Compose: todo viene por Gradle.

---

## Compilar y ejecutar

```bash
# Ejecución normal
./gradlew :desktopApp:run

# Hot reload (recarga al guardar, ideal para desarrollo)
./gradlew :desktopApp:hotRun --auto

# Tests de escritorio
./gradlew :shared:jvmTest

# Empaquetar para el sistema actual (en Linux genera un .deb)
./gradlew :desktopApp:packageDistributionForCurrentOS
# Empaquetar todos los formatos de Linux de una vez (ver empaquetar.sh)
./empaquetar.sh
```

La script `empaquetar.sh` compila en un solo paso **todos** los formatos —uber-jar,
`.deb`, `.rpm`, `.tar.gz` y `.AppImage`—, verifica que cada fichero se generó de verdad
y los deja en la carpeta `dist/`. Si falta alguna herramienta opcional del sistema
(`rpmbuild`, `appimagetool`), ese formato se omite con un aviso y el resto se compila
igual.

Los formatos de empaquetado configurados son `.deb` y `.rpm`
(`desktopApp/build.gradle.kts`), más las tareas propias `packageTarGz` y
`packageAppImage`. El paquete es autocontenido: trae su propio JRE y las herramientas
incluidas viajan **dentro del JAR** (ver [Apartado técnico](#apartado-técnico)).

Ese JRE es una **imagen jlink recortada**, y Compose Desktop solo empaqueta 7 módulos
por defecto (`java.base`, `java.desktop`, `java.xml`, `java.prefs`, `java.logging`,
`java.datatransfer`, `jdk.crypto.ec`). El resto se añade con `modules(...)` en
`desktopApp/build.gradle.kts`; hoy van ahí `java.sql` (SQLite, la persistencia) y
`java.net.http` (`HttpClient`, con el que la pantalla Apps consulta GitHub). **Síntoma
de que falta un módulo:** `NoClassDefFoundError: java/…` al ejecutar el `.tar.gz`, el
`.AppImage`, el `.deb` o el `.rpm`, pero **no** desde el `.jar` ni con
`:desktopApp:run` —esos usan el Java completo del sistema—. La solución es añadir el
módulo ahí y volver a empaquetar.

El **`.tar.gz` se instala solo en el menú de aplicaciones**. Al extraerlo y ejecutar
`Linux Helm/bin/Linux Helm`, el propio lanzador escribe
`~/.local/share/applications/linuxhelm.desktop` —con rutas absolutas a esa copia, sin
pedir contraseña y sin escribir fuera de `$HOME`— y arranca la app; a partir de ese
momento sale en el menú con su icono. Solo se reescribe si algo cambia, así que
repetir el lanzamiento no molesta, y si mueves la carpeta basta con volver a
ejecutarlo para que el `.desktop` se repare solo. Para que ese script ocupe
`bin/Linux Helm`, dentro del tarball el binario real de jpackage se llama
`LinuxHelm` (y su `.cfg` también, porque el lanzador lo localiza con su propio
nombre); la app-image de `build/` —la que usan `.deb`, `.rpm` y `.AppImage`— no se
toca.

El nombre del paquete es **Linux Helm**: Debian y rpm no admiten mayúsculas ni
espacios en el nombre del paquete, así que jpackage lo sanea a `linux-helm`
(fichero `linux-helm_1.0.0_amd64.deb`, instalación en `/opt/linux-helm`, lanzador
`/opt/linux-helm/bin/Linux Helm`), mientras que el menú de aplicaciones sí muestra
**"Linux Helm"**.

---

## Cómo usar la aplicación

### Pantalla principal

Al abrir la app ves el menú lateral con cuatro botones: **Información**,
**Lanzadores**, **Herramientas** y **Configuración**. Todas las pantallas
secundarias tienen un botón **Volver** arriba a la izquierda.

### Información

- Arriba se muestra el **gestor de paquetes** detectado (apt, dnf, pacman, zypper o
  emerge). El botón **Ver sitio** abre su documentación en el navegador.
- Debajo, el expander **"Unidades de almacenamiento detectadas"** lista las particiones
  reales del equipo (estilo Dolphin: oculta la partición EFI, swap, RAID y las
  particiones padre, mostrando solo las hijas). Para cada una verás:
  - Nombre (la etiqueta del volumen, o "Unidad interna/extraíble de X GiB" si no tiene).
  - Punto de montaje, tamaño total y espacio usado.
  - Un indicador de estado con semáforo: verde (sin errores), amarillo (aviso, p. ej.
    montada en solo lectura), gris (sin comprobar) o rojo (errores).
- **Comprobar a fondo**: lanza una comprobación **de solo lectura** con privilegios
  (aparecerá el diálogo gráfico de contraseña de `pkexec`). Según el sistema de archivos:
  - `ext4/ext3/ext2`: lee el estado del journal (`dumpe2fs -h`).
  - `ntfs`: `ntfs-3g.probe --readonly` (detecta dirty e hibernación de Windows).
  - `vfat`: `fsck.fat -n` (detecta el dirty bit).
  - `btrfs`: `btrfs device stats` (contadores de errores de E/S).
- La comprobación **rápida** (sin root) ya se hace al abrir la pantalla: mira los
  contadores de errores del kernel en `/sys/fs/...` para ext4/btrfs y si alguna unidad
  está montada en solo lectura. Si no puede verificar nada, lo pone como "Sin comprobar"
  (nunca marca como correcto algo que no pudo comprobar).
- **Tarjeta "Equipo"**: justo debajo del gestor de paquetes (y encima de las unidades
  de almacenamiento) lee `/proc`, `/etc/os-release` y `/sys/class/thermal` (sin
  procesos ni dependencias) y muestra CPU (modelo y núcleos), carga media, RAM
  usada/total, temperaturas (CPU/NVMe si hay sensor), tiempo encendido, kernel,
  distribución y escritorio. Los campos que el sistema no proporciona simplemente no se
  pintan.

### Lanzadores

Gestor de los accesos directos (`.desktop`) de tu menú de aplicaciones. La lista junta
los de `~/.local/share/applications`, `/usr/share/applications`, `/usr/local/share` y las
exportaciones de Flatpak —con buscador por nombre, comentario o comando— y cada fila
muestra el **icono** al que apunta su acceso: primero el `X-Icon-Path=` si lo trae (una
ruta literal al fichero, como hacen los `.desktop` de JetBrains), si no el `Icon=` resuelto
siguiendo el orden del propio escritorio —**tema activo** (leído de la config de GTK/KDE)
→ `hicolor` (la reserva de la spec, donde las apps instalan los suyos) → cualquier otro
tema instalado— priorizando vectores y tamaños grandes, con PNG y SVG rasterizado a
128 px para que se vea nítido a cualquier escala. **Si falta el tema activo no pasa
nada**: se sigue con el siguiente de la cadena; si no hay icono en ningún sitio, la fila
muestra la inicial del nombre. Indica con una etiqueta si es **Usuario** o **Sistema**.

La búsqueda está optimizada para listas grandes (cientos de accesos): se compara el
**nombre** del fichero antes de hacer `stat()` sobre él, y los listados de cada
directorio se cachean por sesión, de modo que resolver todos los iconos de la pantalla
cuesta unos pocos segundos de CPU **en total** en vez de releer el árbol de temas
(~110.000 entradas) una vez por icono. Al recargar la lista se vacían esos listados
(`limpiarCacheListadosIconos()`) para que se vean los iconos creados a media sesión.

- **Crear** lanza la herramienta incluida `ulxDotDesktopCreator` (la misma que se ofrece
  en la carpeta `ulxTools/`, con su propia ventana). Si por algún motivo la herramienta
  no está desplegada, el botón muestra el aviso **"No se encontró la herramienta de
  creación"** en lugar de fallar en silencio.
- **Editar**: cambia Nombre, Comentario, Comando, Icono y Categorías. Solo se reescriben
  esas cinco claves de `[Desktop Entry]`: el resto del fichero (comentarios, secciones
  `[Desktop Action …]`) queda **byte a byte** igual. Los cambios en ficheros del sistema
  también pasan por `pkexec`.
- **Borrar**: solo el acceso directo, **nunca** la aplicación a la que apunta. El del
  usuario se borra directo; el del sistema, con `pkexec` y aviso previo.

Tras cada operación se refresca la caché del menú (`update-desktop-database`) para que el
cambio se vea al momento; si el comando no está instalado, el menú se entera solo al
volver a iniciar sesión.

### Apps

Lista las apps de terceros definidas en el catálogo (`ulxCatalogo3Apps.kt`). Cada
fila muestra su estado y su botón:

- **No instalada · vX**: aún no la tienes; vX es la última release publicada.
  **Instalar** descarga el `.AppImage` con barra de progreso (puede pesar decenas
  de MB) y lo deja listo en `3apps/<id>/`.
- **Instalada · vX**: lista para usar. **Ejecutar** la abre directa, sin ventana
  de terminal.
- **Actualizable → vY**: tienes una versión antigua; **Actualizar** descarga la
  última por encima de la actual.
- **Eliminar**: solo aparece con la app instalada. Pide confirmación y borra
  `3apps/<id>/` entera (binario y manifiesto); la caché de GitHub se conserva y
  se puede volver a instalar cuando se quiera.

Cada fila muestra además la **licencia** del programa (`licencia` del catálogo;
si no está informada, aparece en ámbar como «no informada»). Arriba de todo hay
un aviso de que son **apps de terceros** y el botón **Aviso legal**, que abre un
diálogo con el texto legal completo y la licencia de cada programa del catálogo.

El **repo** de cada fila es un **hipervínculo**: `owner/nombre` se convierte en
`https://github.com/owner/nombre` (`urlRepositorio()`, que respeta una URL
absoluta si el catálogo la trae) y al pulsarlo se abre la página del proyecto en
el navegador por defecto.

**Recargar** vuelve a consultar GitHub (si no, se usa la caché de 30 minutos); las
apps se consultan **en paralelo**, así que solo se espera al repo más lento. Si
no hay red y tampoco hay caché, la fila avisa del error. Con el catálogo vacío —
el que viene de serie—, la pantalla muestra un mensaje con las instrucciones para
añadir la primera app.

### Herramientas

Esta es la pantalla central de la app: tu lanzador de scripts.

1. Pulsa **Añadir script** y elige el archivo con el diálogo **nativo del escritorio**
   (el Qt de KDE si tienes `kdialog`, el GTK de GNOME si tienes `zenity`, o el
   incluido en la app en su defecto). Se admiten `.sh`, `.jar`, `.py`, `.AppImage`,
   `.run`, `.bin` y binarios sin extensión: el diálogo nativo no filtra por tipo, así
   que todos se ven.
2. En el diálogo escribe el **Nombre** (viene rellenado con el del archivo) y, si
   quieres, un **Sitio web** opcional (p. ej. la página del proyecto). Marca
   **Ejecutar sin terminal** si es una aplicación gráfica (GUI): se lanzará directamente,
   sin abrir ventana de terminal.
3. En la lista pulsas **Ejecutar**: se abre una ventana de terminal con el script
   funcionando. Cuando termine, la terminal se queda abierta para que leas la salida;
   si el script falló, muestra el código de salida. Lo marcado **sin terminal** se lanza
   directo (sin ventana): si ni siquiera arranca, la app lo avisa con un diálogo.
4. **Ver sitio** (solo si pusiste web) abre la página en el navegador.
5. La **papelera** quita el script de la lista. Ojo: borra el registro, **no** el archivo
   en disco; puedes volver a añadirlo cuando quieras.

Cómo se lanza cada tipo de archivo:

| Archivo | Cómo se ejecuta | ¿Necesita +x? |
|---|---|---|
| `.sh` | `bash archivo.sh` | No |
| `.jar` | `java -jar archivo.jar` | No |
| `.py` | `python3 archivo.py` | No |
| Otros (binarios, `.AppImage`…) | Se lanzan directamente | **Sí** |

La app trabaja con el **directorio de trabajo del propio script** (su carpeta), así que
los scripts que usan rutas relativas funcionan igual que si los lanzaras a mano.

Si un archivo desaparece de disco o le falta el permiso +x, la fila muestra un aviso en
rojo y el botón **Ejecutar** queda deshabilitado.

### Configuración

Tres controles dentro de una tarjeta:

- **Tema**: Claro / Oscuro. El cambio es **en vivo** (la UI se repinta al instante) y
  persiste.
- **Idioma**: English / Español / 中文 / Português. Se aplica al instante en todos los
  textos de la interfaz y también persiste.
- **Escala**: 100% / 125% / 150% / 175% / 200%. Multiplica toda la interfaz (y el
  tamaño de la ventana) por el factor elegido; útil en pantallas HiDPI. También cambia
  en vivo.

Los tres ajustes se guardan en la base de datos; la próxima vez que abras la app ya
saldrán aplicados (sin parpadeo del tema/idioma por defecto).

---

## Herramientas incluidas

La pestaña Herramientas trae **tres herramientas** de serie, sin papelera (no se pueden
borrar):

- **`ulxCheckDirtyDrives`**: comprueba y repara particiones NTFS marcadas como *dirty*
  o hibernadas por Windows (`hiberfil.sys` / arranque rápido). Pide `sudo` el propio
  script.
  Documentación: [`README.md`](./ulxTools/ulxCheckDirtyDrives/README.md)
  ([English](./ulxTools/ulxCheckDirtyDrives/README_EN.md)).
- **`ulxFixDiskOwnership`**: detecta discos/particiones secundarios montados con
  propietario `root:root` (típico en `/mnt/...`) y, si lo confirmas, se lo asigna a tu
  usuario. Se ejecuta con tu usuario normal (el script rechaza correr como root).
  Documentación: [`README.md`](./ulxTools/ulxFixDiskOwnership/README.md)
  ([English](./ulxTools/ulxFixDiskOwnership/README_EN.md)).
- **`ulxTarGzInstaller`**: instalador **gráfico** de aplicaciones `.tar.gz` en `/opt/`
  (con creación de lanzador `.desktop`). Al ser una app **GUI**, su `metadata.json`
  declara `"terminal": false` y la app la lanza **directamente, sin abrir terminal**
  (lo mismo que el checkbox *Ejecutar sin terminal* al añadir un script propio).
  Documentación: [`README.md`](./ulxTools/ulxTarGzInstaller/README.md)
  ([English](./ulxTools/ulxTarGzInstaller/README_EN.md)).

Las tres viven en `ulxTools/` y la app las despliega y registra al arrancar (ver
[Apartado técnico](#apartado-técnico)). Para incluir una herramienta nueva basta con
crear su subcarpeta con ejecutable y `metadata.json`: instrucciones en
[`ulxTools/README.md`](./ulxTools/README.md).

---

## Apartado técnico

### Stack

| Componente | Versión / elección |
|---|---|
| Kotlin | 2.4.20 |
| Compose Multiplatform | 1.12.1 |
| Material 3 | 1.12.0-alpha03 |
| kotlinx-coroutines | 1.11.0 (con `coroutines-swing` en desktop) |
| SQLite | `org.xerial:sqlite-jdbc` 3.47.1.0 (JDBC puro) |
| Arquitectura | Módulo `shared` (KMP, solo target JVM) + `desktopApp` (JVM) |

Aunque el proyecto es Kotlin Multiplatform, hoy solo existe el target **JVM/Desktop**:
`shared` contiene el código común y `desktopApp` el punto de entrada.

### Estructura del proyecto

```
LinuxHelm/
├── desktopApp/            # Punto de entrada JVM (main.kt) y empaquetado nativo
├── shared/
│   └── src/commonMain/kotlin/com/example/linuxhelm/
│       ├── App.kt                     # Raíz: tema + navegación animada
│       ├── ui/
│       │   ├── compose/
│       │   │   ├── Screen.kt              # enum Pantalla + BotonVolver
│       │   │   ├── ScreenPrincipal.kt     # Menú principal
│       │   │   ├── ScreenInfo.kt          # Discos, paquetes, equipo y salud
│       │   │   ├── ScreenLanzadores.kt    # Accesos directos .desktop
│       │   │   ├── Screen3Apps.kt         # Apps de terceros (GitHub)
│       │   │   ├── ScreenTools.kt         # Lanzador de scripts
│       │   │   └── ScreenConfiguracion.kt # Idioma, tema y escala
│       │   ├── ulxComponentes/        # MenuSelector, Grafica, BarraScroll (scrollbar) y DialogoAviso
│       │   └── ulxLib/                # Toda la lógica (ver Mapa de módulos)
│       └── composeResources/          # logo, etc.
├── ulxTools/              # Herramientas del sistema (ver ulxTools/README.md)
└── gradle/                # Version catalog (libs.versions.toml)
```

### Mapa de módulos

La separación es estricta: **`ui.compose` solo pinta** (pantallas Compose) y
**`ui.ulxLib` guarda toda la lógica reutilizable**. Las pantallas importan de `ulxLib`
nunca al revés, así que probar la lógica no requiere abrir ninguna ventana.

**`ui/compose/` — Pantallas (solo UI):**

| Fichero | Qué pinta |
|---|---|
| `Screen.kt` | Enum `Pantalla` de navegación + botón `BotonVolver` |
| `ScreenPrincipal.kt` | Menú principal |
| `ScreenInfo.kt` | Discos, paquetes, equipo y chequeos de salud |
| `ScreenLanzadores.kt` | Accesos directos `.desktop`: crear, listar, editar y borrar |
| `Screen3Apps.kt` | Apps de terceros: banner de aviso + diálogo legal con las licencias, filas con estado y licencia, repo enlazado, botones instalar/actualizar/ejecutar/**eliminar** (con confirmación) y barra de progreso |
| `ScreenTools.kt` | Lista de scripts: ejecutar, añadir, quitar y sus diálogos |
| `ScreenConfiguracion.kt` | Idioma, tema y escala |

> Excepción preexistente: `ScreenInfo.kt` trae además su propia lógica de consulta al
> sistema (`getDiskInfo()` leyendo `lsblk`, `quickCheck()`/`deepCheck()` con `pkexec`,
> `detectPackageManager()`) en vez de vivir en `ulxLib`. Es el único punto donde la UI
> hace trabajo de sistema por su cuenta.

**`ui/ulxComponentes/` — Componentes reutilizables (solo UI):**

| Fichero | Qué pinta |
|---|---|
| `MenuSelector.kt` | Desplegable genérico de los ajustes (tema, idioma, escala) |
| `Grafica.kt` | `Grafica` (curva) y `TarjetaGrafica` (tarjeta con curva) del dashboard |
| `BarraScroll.kt` | `ColumnConBarra`: sustituto de `Column` con scrollbar vertical propia (ver «Scrolls con barra») |
| `DialogoAviso.kt` | `DialogoAviso`: diálogo de aviso estándar (título + mensaje con scroll y tope de 300 dp + **Cerrar**); lo usan Lanzadores y 3apps, que antes lo tenían duplicado |

**`ui/ulxLib/` — Lógica:**

| Fichero | Responsabilidad | Funciones clave |
|---|---|---|
| `ulxScripts.kt` | Lanzamiento de scripts | `buildCommand()` (comando según extensión), `needsExecuteBit()`, `openScriptInTerminal()` (terminal con salida legible al final), `openScriptDirect()` (apps GUI **sin** terminal), `pickScriptFile()` (kdialog → zenity → JFileChooser) |
| `ulxDB.kt` | Persistencia: SQLite en `~/.config/ulx/LinuxHelm/lh.db` | `connect()` + migraciones de columnas (y de paso llama al despliegue de herramientas), `upsertScript()` / `deleteScript()` / `getAllScripts()`, ajustes clave-valor |
| `ulxDespliegue.kt` | **Creación y movimiento de ficheros al arrancar** (rutas base de todo lo que la app escribe en disco) | Rutas base de escritura (`configDir`, `tools/`, `3apps/`, staging), `seedSystemTools()` (despliega `ulxTools/` en cada arranque: extraer → descubrir → copiar con `+x` → podar), `extractResourceTree()` (árbol desde disco en dev o desde dentro del JAR empaquetado), `herramientaEnTools()` |
| `ulxSystemTools.kt` | Descubrimiento de herramientas (funciones puras, testeables; **solo lectura**) | `discoverTools()` recursivo, `findMainExecutable()`, parsers JSON mínimos (`jsonStringField` / `jsonBoolField`) |
| `ulxCatalogo3Apps.kt` | **Catálogo editable** de apps de terceros: el único fichero que toca el usuario para añadir programas | `catalogo3Apps` (lista de `AppCatalogo`: `id`, `repo` `owner/nombre`, `patronAsset` (regex), `tipo`, `nombre`, `descripcion`, `licencia` (SPDX) y `selectorAsset` opcional); entrada de ejemplo de bauh |
| `ulx3Apps.kt` | Lógica de la pantalla Apps de terceros (GitHub) | `consultarUltimaRelease()` (API de GitHub con caché de 30 min y caché vieja como red de seguridad), `parseReleaseGitHub()`, `elegirAsset()` (regex o `selectorAsset`), `estado3Apps()` (NoInstalada/Instalada/Actualizable), `descargarYInstalar()` (`.part` → `+x` → `instalada.json` → `limpiarVersionesAnteriores()`, que borra la versión anterior porque el asset lleva la versión en el nombre), `desinstalarApp()` (borra `3apps/<id>/` entera sin tocar la caché), `urlRepositorio()` (URL de la página del repo, para el hipervínculo de la fila), `ejecutarApp()` (reintento con `APPIMAGE_EXTRACT_AND_RUN=1`) |
| `ulxSysInfo.kt` | Datos del equipo (tarjeta Equipo de Información) | Parsers puros de `/proc` (cpuinfo, meminfo, uptime, loadavg), `/etc/os-release` y térmicas de `/sys/class/thermal`; `leerEquipo()`, `formatUptime()`, `formatRam()` |
| `ulxDesktop.kt` | Gestor de accesos directos `.desktop` (pantalla Lanzadores) | `parseLanzador()`, `aplicarEdicion()` (reescribe solo `[Desktop Entry]`), `cargarLanzadores()` (usuario → sistema → Flatpak), `guardarEdicion()`, `borrarLanzador()` (usuario directo / sistema con `pkexec`); iconos: `rutaIconoCacheada()` (prioridad de `X-Icon-Path=`), `temaIconoActivo()` (tema del escritorio desde GTK/KDE), `resolverRutaIcono()` (XDG + temas en orden activo → hicolor → resto, con caché de resultados **y** de listados por directorio — `limpiarCacheListadosIconos()` al recargar—) y `cargarIconoBitmap()` (PNG/JPEG… y SVG rasterizado con skia) |
| `ulxSettings.kt` | Ajustes globales (idioma, tema, escala) con caché en memoria | `loadAndApply()` antes del primer pintado (sin parpadeo); la escala es observable y reescala la UI en caliente |
| `ulxLang.kt` / `ulxLangManager.kt` | Textos de la UI (i18n: EN, ES, ZH, PT) | `applySaved(lang)` + `setEnglish()` / `setSpanish()` / `setChinese()` / `setPortuguese()` |
| `ulxColor.kt` / `ulxColorManager.kt` | Paleta observable y temas | `setLight()` / `setDark()` / `colorScheme()`; las pantallas jamás crean `Color()` a mano |

Los cubren los tests: `UlxScriptsTest` (lanzamiento), `UlxSystemToolsTest` y
`UlxSysInfoTest` (parsers), `UlxDesktopTest` (accesos `.desktop`), `Ulx3AppsTest`
(parsers de releases de GitHub, selección de asset, estados y lectura de la
instalación) y `SharedCommonTest` / `SharedLogicDesktopTest`.

### Navegación

El estado de navegación vive en la raíz (`App.kt`) como un `mutableStateOf` del enum
`Pantalla { Principal, Info, Lanzadores, Apps, Tools, Configuracion }`. `AnimatedContent` transiciona
entre pantallas (entra desde la derecha con fade, sale hacia la izquierda). La pantalla
principal recibe `onNavigate`, las secundarias solo `onVolver`: así ninguna pantalla
secundaria sabe a qué pantalla se devuelve, el flujo se controla todo desde la raíz.

### Persistencia: SQLite

Todo el estado persistente usa **una única BD SQLite** en
`~/.config/ulx/LinuxHelm/lh.db` (estándar XDG para configuración), gestionada por el
objeto `ulxDB` (JDBC puro, todas las llamadas bloqueantes → siempre desde `Dispatchers.IO`).

Se eligió SQLite en lugar de JSON por la **escritura atómica** (no puede quedarse un
fichero corrupto a mitad si la app se cierra en mal momento) y por tener una única
fuente de verdad.

Tablas:

```sql
scripts (id, name, description, website, path UNIQUE, deletable, terminal)
settings (key PRIMARY KEY, value)
```

- **`scripts`**: los scripts del usuario (`deletable = 1`) y las herramientas de serie
  (`deletable = 0`, la UI no muestra papelera y el `DELETE` propio también lo comprueba,
  doble protección). `path` con `UNIQUE` + `ON CONFLICT DO UPDATE` hace que "re-añadir"
  el mismo archivo sirva para **editar** nombre/web/sin-terminal sin pantalla de edición
  aparte.
- **`terminal`**: cómo se lanza — `1` en terminal del sistema (por defecto, para
  prompts/sudo/stdin) y `0` directo para apps **gráficas** (GUI), sin ventana de
  terminal. Lo declara cada herramienta en su `metadata.json` (`"terminal": false`) o
  el usuario con el checkbox al añadir el script.
- **`settings`**: clave-valor con ajustes (`lang`, `theme`, `escala`). Se guardan **claves
  estables** (`"dark"`, `"Español"`…), nunca etiquetas traducidas, para que cambiar de
  idioma no rompa la interpretación del valor guardado.
- Hay **migración manual** de columnas (`PRAGMA table_info` + `ALTER TABLE`) porque
  `CREATE TABLE IF NOT EXISTS` no añade columnas a tablas existentes (así llegaron
  `deletable` y `terminal` a las BDs de versiones anteriores).

### Herramientas del sistema (system tools)

Cada herramienta vive en `ulxTools/<nombre>/` con su ejecutable y un `metadata.json`
(obligatorio: `name`, `description`, `website` y opcional `terminal`). `shared/build.gradle.kts` copia cada
subcarpeta **dentro del JAR** como recurso bajo el prefijo `ULXTools/`
(`jvmProcessResources`). En runtime, `ulxDespliegue.seedSystemTools()` (llamada
desde `ulxDB.connect()`):

1. Extrae el árbol de recursos a una carpeta de preparación
   (`~/.config/ulx/LinuxHelm/.ulx-staging`).
2. Descubre las herramientas válidas (ejecutable + `metadata.json`; la principal es el
   fichero con el nombre de la carpeta).
3. Copia **solo los ejecutables** a `~/.config/ulx/LinuxHelm/tools/` (plano, con `+x`).
4. Las registra en la BD con `deletable = 0` y sus metadatos (upsert, idempotente).
5. Poda las herramientas que ya no existan y limpia la antigua carpeta `ULX Tools/`
   de versiones previas.

Se redespliega **en cada arranque**, así que al actualizar la app las herramientas
quedan siempre en su última versión. Al viajar en el classpath, funciona igual con
`run`, `.deb`, AppImage o tar.gz, sin necesitar la carpeta `ulxTools/` en disco. Cómo
añadir una herramienta nueva: [`ulxTools/README.md`](./ulxTools/README.md).

### Apps de terceros (catálogo editable)

La pantalla **Apps** consulta la API pública de GitHub, muestra la última release
de cada repositorio del catálogo, deja **instalar su `.AppImage`** con barra de
progreso y **ejecutarlo** (o actualizarlo) desde la propia app: sin instalador,
sin terminal y sin raíces.

- **Dónde se guardan**: `~/.config/ulx/LinuxHelm/3apps/<id>/` — el binario con
  `+x` y un `instalada.json` (`{"tag":…,"asset":…}`) con lo que hay instalado.
  **No** es `tools/`: esa carpeta sigue siendo solo para las herramientas de
  serie que trae LinuxHelm.
- **Cómo añadir un programa**: el catálogo viene **vacío a propósito**; se añade
  una entrada en `catalogo3Apps` (fichero `ulxCatalogo3Apps.kt`) y se recompila:

```kotlin
AppCatalogo(
    id = "bauh",                                  // único: es la carpeta en 3apps/
    repo = "vinifmor/bauh",                       // owner/repo en GitHub
    patronAsset = """^bauh-.*-x86_64\.AppImage$""", // regex sobre el nombre del asset
    nombre = "bauh",                              // opcional
    descripcion = "Gestor gráfico de paquetes",   // opcional
    licencia = "Zlib",                           // SPDX: obligatorio en la práctica
)
```

- `patronAsset` debe **fijar la arquitectura** (`x86_64`, `aarch64`…): con un
  patrón vago se puede bajarse el asset equivocado.
- `selectorAsset` (una función `(List<AssetGitHub>) -> AssetGitHub?`) sustituye a
  la regex cuando el repositorio es raro y hay que elegir a mano.
- `tipo` es `APPIMAGE` de momento; el resto de formatos están previstos, no
  implementados.
- **El nombre del asset cambia en cada release** (lleva la versión dentro): por
  eso la regex usa `.*`. Tras instalar o actualizar se borra la versión
  anterior, así que en `3apps/<id>/` solo queda el binario vigente —nunca un
  `.part`— y ejecutar siempre apunta al fichero que anota `instalada.json`.
- La consulta se cachea **30 minutos** en `3apps/.cache/` (la API de GitHub
  anónima admite 60 peticiones/hora) y, sin red, se usa la caché vieja como
  última versión conocida.
- Si la AppImage no arranca por falta de `libfuse2`, se reintenta con
  `APPIMAGE_EXTRACT_AND_RUN=1`.
- `licencia` es el identificador **SPDX** del proyecto (`"Zlib"`, `"GPL-3.0"`,
  `"AGPL-3.0"`…): GitHub lo muestra en la ficha del repositorio. Se pinta en la
  fila y en el **aviso legal** de la pantalla (junto con el aviso de que son
  apps de terceros); si se omite, la ficha avisa de que no está informada.

### Ejecución de scripts

`ulxScripts.kt` construye el comando según la extensión (`bash` / `java -jar` /
`python3` / ejecución directa) y lo lanza en una **terminal del sistema** con
`ProcessBuilder`. ¿Por qué terminal y no un proceso en segundo plano? Para que el
usuario pueda interactuar: prompts, stdin y la contraseña de `sudo` (que pide la propia
terminal).

- **Sin terminal cuando no hace falta** (`terminal = false`): las apps gráficas (GUI)
  se lanzan directamente con `openScriptDirect()` — sin ventana de terminal — y la UI
  avisa si el proceso ni siquiera arranca. Se declara en el `metadata.json` de las
  herramientas del sistema, o con el checkbox del diálogo "Añadir script" para las del
  usuario (columna `terminal` de la BD).
- Lista de terminales conocidas de mayor a menor probabilidad, con dos estilos de
  invocación: quienes reciben el comando como cadena tras `-e` (gnome-terminal,
  xfce4-terminal…) y quienes reciben argv separado (konsole, xterm, kitty…).
- Se busca en el `PATH` sin lanzar subprocess; si no hay ninguna, la UI avisa.
- El comando interior encadena: lanzar → capturar `$?` → mostrar código de salida si
  hubo error → `read -n1` para mantener la terminal abierta. Toda la línea va con
  `shellQuote` (comillas simples) para que rutas con espacios o `$` no se rompan.
- Directorio de trabajo = carpeta del archivo.

### Selección del archivo (diálogo nativo)

`pickScriptFile()` (`ulxScripts.kt`) prueba, en orden:

1. **`kdialog --getopenfilename`** (KDE): el diálogo Qt nativo, con el mismo look que
   Dolphin.
2. **`zenity --file-selection`** (GNOME y otros): el diálogo GTK nativo.
3. **`JFileChooser`** con aspecto GTK y tamaño relativo a la pantalla (último recurso).

kdialog y zenity son procesos aparte: la respuesta vuelve por su **stdout** (la ruta
elegida) y su **código de salida** (0 = aceptado, 1 = cancelado), sin D-Bus ni señales.
Cancelar nunca abre el siguiente diálogo.

> Por qué no el XDG Desktop Portal (`gdbus` + `dbus-monitor`): comprobado en el bus real
> que la señal `Request.Response` se entrega en *unicast* al proceso `gdbus` que hizo la
> llamada —y que muere justo al devolver la ruta del objeto—, de modo que ningún oyente
> externo la recibe jamás y la app quedaba esperando eternamente. Con herramientas CLI,
> esa vía es insalvable.

### Escala de interfaz (HiDPI)

La escala (100–200%) se guarda en `settings` (`escala`) como porcentaje; la UI lo
convierte a factor (`"150%"` → 1.5). `main.kt` crea la ventana fija de 1150×760 dp
**multiplicada por la escala**, y `App.kt` provee `LocalDensity` con
`Density(density * escala, fontScale)`. En Compose, sp→px se calcula como
`sp × fontScale × density`, así que un factor uniforme sobre `density` escala toda la
interfaz sin doble escala. Es observable, así que el cambio es en vivo.

### Tema y colores

- `ulxColor`: **todos** los colores de la app como variables respaldadas por
  `mutableStateOf`, de modo que son observables en composición: al cambiar de tema la UI
  se repinta sola, sin reiniciar la ventana. Las pantallas nunca crean un `Color(...)` a
  mano.
- `ulxColorManager`: la **única fuente de verdad** de los valores de cada paleta
  (claro/oscuro) y traductor a `ColorScheme` de Material 3, para que botones, campos y
  diálogos usen la paleta de la app en vez del morado por defecto de M3.
- Los colores semánticos (`exito`, `aviso`, `error`, `desconocido`) alimentan los
  semáforos de salud de los discos.

### Scrolls con barra

Toda zona cuyo contenido pueda no caber en la ventana —pantalla completa, paneles
con `heightIn(max = …)` y **cuerpos de diálogo**— usa `ColumnConBarra`
(`ui/ulxComponentes/BarraScroll.kt`): un sustituto directo de `Column` que
recibe el mismo modifier (con su `verticalScroll(state)` dentro, sin cambiar el
comportamiento del scroll) y le superpone una scrollbar en el borde derecho. La
barra **solo aparece si el contenido desborda**, se arrastra con el ratón (la
rueda ya la mueve el scroll normal) y usa la paleta `ulxColor`, así que se
adapta al tema. Está dibujada a mano en `commonMain`: el `VerticalScrollbar`
nativo de Compose Multiplatform vive en `skikoMain` y no es visible desde las
pantallas.

### Internacionalización

`ulxLang` contiene todas las cadenas como variables con defecto en inglés;
`ulxLangManager` las reasigna con `setSpanish()`, `setChinese()`, `setPortuguese()`…
Las **claves de guardado** son los literales fijos del selector
(`"English"`, `"Español"`, `"中文 (zhōngwén)"`, `"Português"`), que nunca se traducen.

### Ajustes al arranque (sin parpadeo)

`main.kt` llama a `ulxSettings.loadAndApply()` **antes** de crear la ventana: la BD se
lee una vez al arrancar y queda en caché en memoria (ninguna query SQLite dentro de una
composición). Al cambiar ajustes en Configuración, `saveLang`/`saveTheme`/`saveEscala`
actualizan caché + aplican + persisten en IO.

### Información del sistema

- `getDiskInfo()` ejecuta `lsblk -b -P` y parsea la salida (incluyendo los escapes
  `\x20` de lsblk), filtra partition tables (EFI por GUID, swap, RAID, LVM, `/boot`…)
  y calcula el uso real con `File.totalSpace`/`usableSpace` cuando la unidad está
  montada.
- `quickCheck` (sin root): contadores de errores del kernel vía
  `/sys/fs/ext4/<dev>/errors_count` y `/sys/fs/btrfs/<uuid>/devinfo/*/error_stats`, más
  detección de montaje en solo lectura (`/proc/self/mounts`).
- `deepCheck` (con `pkexec`, solo lectura): comando según el FS, interpretando códigos
  de salida y texto (p. ej. los códigos 3/4/5 de `ntfs-3g.probe` = dañado / hibernado /
  dirty).
- **Tarjeta "Equipo"** (`ulxLib/ulxSysInfo.kt`): parsers puros sobre texto de
  `/proc/cpuinfo`, `/proc/meminfo`, `/proc/uptime`, `/proc/loadavg`,
  `/etc/os-release` y las zonas térmicas de `/sys/class/thermal` (descarta lecturas
  fuera de rango plausible y se queda con el máximo por sensor, porque la CPU tiene
  varias zonas). Cero procesos y cero dependencias: son ficheros leídos en
  `Dispatchers.IO` y formateados sin locale (`formatUptime` → "2d 14:03:55",
  `formatRam` → "7.6 GB / 15.5 GB (49 %)").

---

## Tests

```bash
./gradlew :shared:jvmTest
```

Hay tests en `shared/src/commonTest` y `shared/src/jvmTest`: `SharedCommonTest`,
`SharedLogicDesktopTest`, `UlxScriptsTest` (lanzamiento de scripts),
`UlxSysInfoTest` (lectura de `/proc`, `/etc/os-release`, temperaturas…),
`UlxSystemToolsTest` (metadatos y despliegue de las herramientas del sistema),
`BarraScrollTest` (matemática del arrastre de la scrollbar),
`UlxDesktopTest` (parseo y reescritura de accesos `.desktop`, resolución de iconos XDG
y decodificación real de PNG/SVG, prioridad de `X-Icon-Path`, orden de temas
activo → hicolor → resto, lectura del tema activo de GTK/KDE e invalidación de la
caché de listados) y `Ulx3AppsTest` (parsers de releases de GitHub, selección del
asset por regex o `selectorAsset`, estados de instalación, lectura de `3apps/`,
limpieza de versiones anteriores y desinstalación — sin red). En total, 88 tests.
