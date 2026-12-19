> ### [Documentación en español](README.md)

<div align="center">
  <img src="shared/src/commonMain/composeResources/drawable/logo.png" alt="Linux Helm logo" width="180">
</div>

# LinuxHelm

**LinuxHelm** is a desktop application for Linux built with **Kotlin** and
**Compose Multiplatform**. It works as a system utilities panel: it shows information
about your machine (package manager, disks and their health status), lets you
**add and run scripts** from a graphical interface, and ships with three system tools:
`ulxCheckDirtyDrives` (fixes NTFS partitions left "dirty" by Windows),
`ulxFixDiskOwnership` (fixes secondary disks mounted with the `root:root` owner) and
`ulxTarGzInstaller` (graphical installer for `.tar.gz` applications into `/opt/`,
launched without a terminal).

- Multilingual: **English**, **Español**, **中文**, **Português** (English by default).
- **Light** and **dark** theme, persisted between sessions.
- Scripts and settings are stored in SQLite (`~/.config/ulx/LinuxHelm/lh.db`), so they
  survive restarts.
- Adjustable **UI scale** (100–200%) for HiDPI screens, applied live and persisted.

---

## Contents

- [Features](#features)
- [Requirements](#requirements)
- [Building and running](#building-and-running)
- [How to use the application](#how-to-use-the-application)
- [Bundled tools](#bundled-tools)
- [Technical section](#technical-section)
- [Project structure](#project-structure)
- [Map of modules](#map-of-modules)
- [Tests](#tests)

---

## Features

| Screen | What it offers |
|---|---|
| **Home** | Menu with the app logo and access to every screen. |
| **Information** | Detected package manager (with a link to its wiki), a disk list with size, usage and health status (quick and deep check) and a **Machine** card (CPU, RAM, temperatures, uptime, kernel, distribution and desktop). |
| **Launchers** | `.desktop` launcher manager: lists the user's and the system's entries (with a search box and each entry's **icon**), edits name/comment/command/icon/categories and deletes them (via `pkexec` when needed); **Create** runs the bundled `ulxDotDesktopCreator` tool. |
| **Apps** | Third-party apps from GitHub: queries a repository's latest release, installs its `.AppImage` into `~/.config/ulx/LinuxHelm/3apps/` with a progress bar and runs, updates or **removes** it from the screen itself. Includes a notice that these are third-party apps, a **legal notice** with each program's licence and a remove button with confirmation. The catalogue is hand-edited in `ulxCatalogo3Apps.kt`. |
| **Tools** | Script launcher: add `.sh`, `.jar`, `.py`, `.AppImage`, binaries… and run them in a terminal —or directly, without a terminal, for GUI apps. |
| **Settings** | Language, theme (light/dark) and UI scale (100–200%) selectors, saved instantly. |

Useful details:

- **Scripts are never moved or copied**: only the path you picked is stored.
- Running one opens a **real terminal window**: you can answer prompts, type your
  `sudo` password and watch the output live.
- The terminal **stays open after the script finishes** ("Press any key to close") so
  you can read the result, and reports the exit code if it failed.
- **Graphical (GUI) apps** can be marked **without terminal** (the checkbox when adding
  them, or `"terminal": false` in a bundled tool's `metadata.json`): they launch
  directly with no window, and the app warns you if they fail to even start.
- The app detects when a script **no longer exists** or **lacks execute permission
  (+x)** and warns you before it fails.
- Bundled tools **cannot be deleted** from the interface.

---

## Requirements

**To use the app** (Linux):

- Any desktop with a terminal emulator installed
  (`gnome-terminal`, `konsole`, `xfce4-terminal`, `kitty`, `xterm`…; `x-terminal-emulator`,
  the Debian/Ubuntu standard, is tried first).
- `lsblk` (from `util-linux`, preinstalled on most distros) for the Information screen.
- Optional, for the **deep** disk check: `pkexec` (policykit) and the matching
  filesystem tools (`e2fsprogs`, `ntfs-3g`, `dosfstools`, `btrfs-progs`).
- For the bundled `ulxCheckDirtyDrives` tool: the **`ntfs-3g`** package
  (`sudo apt install ntfs-3g`).
- For the bundled `ulxTarGzInstaller` tool: **`tar`** (GNU tar) and **`pkexec`**
  (policykit), present in every Linux desktop.
- Optional, for the native file picker: **`kdialog`** (KDE) or **`zenity`** (GNOME and
  others). With neither installed, the dialog built into the app is used.

**To build from source**:

- JDK 17 or newer (Gradle's toolchain plugin resolves it automatically if missing).
- No need to install Kotlin or Compose: everything comes through Gradle.

---

## Building and running

```bash
# Normal run
./gradlew :desktopApp:run

# Hot reload (reloads on save, ideal for development)
./gradlew :desktopApp:hotRun --auto

# Desktop tests
./gradlew :shared:jvmTest

# Package for the current OS (produces a .deb on Linux)
./gradlew :desktopApp:packageDistributionForCurrentOS
# Package every Linux format at once (see empaquetar.sh)
./empaquetar.sh
```

The `empaquetar.sh` script builds **every** format in one step — uber-jar, `.deb`,
`.rpm`, `.tar.gz` and `.AppImage` —, verifies that each file was actually produced and
leaves them in the `dist/` folder. If an optional system tool is missing (`rpmbuild`,
`appimagetool`), that format is skipped with a warning and the rest still builds.

Configured packaging formats are `.deb` and `.rpm` (`desktopApp/build.gradle.kts`),
plus the custom `packageTarGz` and `packageAppImage` tasks. The package is
self-contained: it ships its own JRE and
the bundled tools travel **inside the JAR** (see [Technical section](#technical-section)).

That JRE is a **trimmed jlink image**, and Compose Desktop only packages 7 modules by
default (`java.base`, `java.desktop`, `java.xml`, `java.prefs`, `java.logging`,
`java.datatransfer`, `jdk.crypto.ec`). Any extra module goes into `modules(...)` in
`desktopApp/build.gradle.kts`; today it carries `java.sql` (SQLite, persistence) and
`java.net.http` (`HttpClient`, used by the Apps screen to query GitHub). **Symptom of
a missing module:** `NoClassDefFoundError: java/…` when running the `.tar.gz`, the
`.AppImage`, the `.deb` or the `.rpm`, but **not** from the `.jar` or
`:desktopApp:run` —those use the full system Java—. The fix is adding the module
there and packaging again.

The **`.tar.gz` installs itself into the application menu**. Extract it and run
`Linux Helm/bin/Linux Helm`: the launcher itself writes
`~/.local/share/applications/linuxhelm.desktop` — with absolute paths to that copy,
no password prompt, and nothing written outside `$HOME` — then starts the app; from
then on it shows up in the menu with its icon. It is only rewritten when something
actually changes, so running it again is harmless, and if you move the folder, run
it once more and the `.desktop` repairs itself. For that script to occupy
`bin/Linux Helm`, inside the tarball jpackage's real binary is named `LinuxHelm`
(and its `.cfg` too, because the launcher locates it by its own name); the app-image
under `build/` — the one used by `.deb`, `.rpm` and `.AppImage` — is left untouched.

The package name is **Linux Helm**: Debian and rpm package names cannot contain
uppercase or spaces, so jpackage sanitizes it to `linux-helm` (file
`linux-helm_1.0.0_amd64.deb`, installed under `/opt/linux-helm`, launcher
`/opt/linux-helm/bin/Linux Helm`), while the applications menu does show
**"Linux Helm"**.

---

## How to use the application

### Home screen

On launch you see the menu with three buttons: **Information**, **Tools** and
**Settings**. Every secondary screen has a **Back** button at the top left.

### Information

- At the top is the detected **package manager** (apt, dnf, pacman, zypper or emerge).
  The **Check site** button opens its documentation in your browser.
- Below, the **"Detected storage drives"** expander lists the real partitions of the
  machine (Dolphin-style: EFI, swap, RAID and parent partitions are hidden, only children
  are shown). For each drive you get:
  - Name (the volume label, or "Internal/removable drive of X GiB" if unlabeled).
  - Mount point, total size and used space.
  - A traffic-light status indicator: green (no errors), yellow (warning, e.g. mounted
    read-only), grey (unchecked) or red (errors).
- **Deep check**: runs a **read-only** check with elevated privileges (the `pkexec`
  password dialog will appear). Depending on the filesystem:
  - `ext4/ext3/ext2`: reads the journal state (`dumpe2fs -h`).
  - `ntfs`: `ntfs-3g.probe --readonly` (detects dirty flag and Windows hibernation).
  - `vfat`: `fsck.fat -n` (detects the dirty bit).
  - `btrfs`: `btrfs device stats` (I/O error counters).
- The **quick** check (no root) already runs when the screen opens: it reads the kernel
  error counters in `/sys/fs/...` for ext4/btrfs and detects drives mounted read-only.
  When it cannot verify anything, it reports "Unchecked" (it never claims something is
  fine without having verified it).
- The **Machine** card: right below the package manager (and above the storage drives)
  it reads `/proc`, `/etc/os-release` and `/sys/class/thermal` (no processes, no
  dependencies) and shows CPU (model and cores), load average, RAM used/total,
  temperatures (CPU/NVMe when a sensor exists), uptime, kernel, distribution and
  desktop. Whatever the system does not provide simply is not drawn.

### Launchers

Manager of the application menu's shortcuts (`.desktop` files). The list merges
`~/.local/share/applications`, `/usr/share/applications`, `/usr/local/share` and the
Flatpak exports —with a search box filtering by name, comment or command— and every
row shows the **icon** its shortcut points to: first the `X-Icon-Path=` value when the
file provides one (a literal path to the file, as JetBrains `.desktop` files do), then
the `Icon=` resolved following the desktop's own order —**active theme** (read from the
GTK/KDE config) → `hicolor` (the spec's reserved namespace, where apps install theirs)
→ any other installed theme— prioritising vectors and large sizes, with PNGs and SVGs
rasterised at 128 px so they stay sharp at any scale. **If the active theme is missing
nothing breaks**: the chain simply continues with the next entry; if no icon exists
anywhere, the row falls back to the name's initial. A label marks each entry as
**User** or **System**.

The search is optimised for large lists (hundreds of shortcuts): the file's **name**
is compared before running `stat()` on it, and each directory listing is cached for
the session, so resolving every icon on the screen costs a few seconds of CPU **in
total** instead of re-reading the theme tree (~110,000 entries) once per icon. When
the list is reloaded those listings are cleared (`limpiarCacheListadosIconos()`) so
icons created mid-session show up.

- **Create** launches the bundled `ulxDotDesktopCreator` tool (the same one shipped in
  the `ulxTools/` folder, with its own window). If for some reason the tool is not
  deployed, the button shows the **"No se encontró la herramienta de creación"**
  notice instead of failing silently.
- **Edit**: changes Name, Comment, Command, Icon and Categories. Only those five keys
  of `[Desktop Entry]` are rewritten: the rest of the file (comments, `[Desktop
  Action …]` sections) stays **byte for byte** identical. Changes to system files also
  go through `pkexec`.
- **Delete**: only the shortcut, **never** the application it points to. The user's
  one is deleted directly; the system's, with `pkexec` and a prior warning.

After each operation the menu cache is refreshed (`update-desktop-database`) so the
change shows up immediately; if that command is not installed, the menu only learns
about it on the next login.

### Apps

Lists the third-party apps defined in the catalogue (`ulxCatalogo3Apps.kt`). Each
row shows its state and its button:

- **Not installed · vX**: you don't have it yet; vX is the latest published
  release. **Install** downloads the `.AppImage` with a progress bar (tens of MB)
  and leaves it ready in `3apps/<id>/`.
- **Installed · vX**: ready to use. **Run** opens it directly, with no terminal
  window.
- **Update available → vY**: you have an older version; **Update** downloads the
  latest one over the current file.
- **Remove**: only shown once the app is installed. It asks for confirmation and
  deletes the whole `3apps/<id>/` folder (binary and manifest); the GitHub cache
  is kept and you can install it again whenever you want.

Each row also shows the program's **licence** (the catalogue's `licencia`; when
it is not stated it appears in amber as "not stated"). At the top there is a
notice that these are **third-party apps** plus a **Legal notice** button opening
a dialog with the full legal text and the licence of every program in the
catalogue.

The **repo** on each row is a **hyperlink**: `owner/name` becomes
`https://github.com/owner/name` (`urlRepositorio()`, which keeps an absolute URL
when the catalogue provides one) and clicking it opens the project page in the
default browser.

**Reload** queries GitHub again (otherwise the 30-minute cache is used); the apps
are queried **in parallel**, so only the slowest repository is waited for. If there
is no network and no cache either, the row reports the error. With an empty
catalogue — the one that ships by default — the screen shows a message with the
instructions to add the first app.

### Tools

This is the heart of the app: your script launcher.

1. Click **Add script** and pick the file with the **desktop-native dialog** (KDE's Qt
   dialog via `kdialog`, GNOME's GTK dialog via `zenity`, or the dialog built into the
   app as a last resort). Supported: `.sh`, `.jar`, `.py`, `.AppImage`, `.run`, `.bin`
   and extensionless binaries — the native dialog applies no type filter, so every
   file is visible.
2. In the dialog, type the **Name** (pre-filled with the file name) and, optionally, a
   **Website** (e.g. the project's page). Tick **Run without terminal** for a graphical
   application (GUI): it will launch directly, with no terminal window.
3. In the list, click **Run**: a terminal window opens with the script running. When it
   finishes, the terminal stays open so you can read the output; if the script failed,
   the exit code is shown. Anything marked **without terminal** launches directly (no
   window): if it fails to even start, the app tells you with a dialog.
4. **Check site** (only if you provided a URL) opens the page in the browser.
5. The **trash** removes the script from the list. Note: it deletes the record, **not**
   the file on disk; you can add it again anytime.

How each file type is launched:

| File | How it runs | Needs +x? |
|---|---|---|
| `.sh` | `bash file.sh` | No |
| `.jar` | `java -jar file.jar` | No |
| `.py` | `python3 file.py` | No |
| Others (binaries, `.AppImage`…) | Executed directly | **Yes** |

The app sets the **working directory to the script's own folder**, so scripts using
relative paths work exactly as if you launched them by hand.

If a file disappears from disk or lacks the +x permission, its row shows a red warning
and the **Run** button is disabled.

### Settings

Three controls inside a card:

- **Theme**: Light / Dark. The change is **live** (the UI repaints instantly) and
  persisted.
- **Language**: English / Español / 中文 / Português. Applied instantly to every string
  in the interface, also persisted.
- **Scale**: 100% / 125% / 150% / 175% / 200%. Multiplies the whole UI (and the window
  size) by the chosen factor; useful on HiDPI screens. Also applied live.

All three settings are stored in the database; the next time you open the app they are
already applied (no flash of the default theme/language).

---

## Bundled tools

The Tools tab ships **three built-in** tools with no trash icon (they cannot be deleted):

- **`ulxCheckDirtyDrives`**: checks and repairs NTFS partitions flagged as *dirty* or
  hibernated by Windows (`hiberfil.sys` / fast startup). The script itself asks for
  `sudo`.
  Documentation: [`README_EN.md`](./ulxTools/ulxCheckDirtyDrives/README_EN.md)
  ([Español](./ulxTools/ulxCheckDirtyDrives/README.md)).
- **`ulxFixDiskOwnership`**: detects secondary disks/partitions mounted with the
  `root:root` owner (typical under `/mnt/...`) and, if you confirm, hands them over to
  your user. It runs as your normal user (the script refuses to run as root).
  Documentation: [`README_EN.md`](./ulxTools/ulxFixDiskOwnership/README_EN.md)
  ([Español](./ulxTools/ulxFixDiskOwnership/README.md)).
- **`ulxTarGzInstaller`**: **graphical** installer for `.tar.gz` applications into
  `/opt/` (with `.desktop` launcher creation). Being a **GUI** app, its `metadata.json`
  declares `"terminal": false`, so the app launches it **directly, without opening a
  terminal** (same as the *Run without terminal* checkbox when adding your own script).
  Documentation: [`README_EN.md`](./ulxTools/ulxTarGzInstaller/README_EN.md)
  ([Español](./ulxTools/ulxTarGzInstaller/README.md)).

All three live in `ulxTools/` and are deployed and registered by the app on launch (see
[Technical section](#technical-section)). To ship a new tool, just create its folder
with the executable and a `metadata.json`: instructions in
[`ulxTools/README.md`](./ulxTools/README.md).

---

## Technical section

### Stack

| Component | Version / choice |
|---|---|
| Kotlin | 2.4.20 |
| Compose Multiplatform | 1.12.1 |
| Material 3 | 1.12.0-alpha03 |
| kotlinx-coroutines | 1.11.0 (with `coroutines-swing` on desktop) |
| SQLite | `org.xerial:sqlite-jdbc` 3.47.1.0 (pure JDBC) |
| Architecture | `shared` module (KMP, JVM-only target) + `desktopApp` (JVM) |

Although the project is Kotlin Multiplatform, only the **JVM/Desktop** target exists
today: `shared` holds the common code and `desktopApp` the entry point.

### Project structure

```
LinuxHelm/
├── desktopApp/            # JVM entry point (main.kt) and native packaging
├── shared/
│   └── src/commonMain/kotlin/com/example/linuxhelm/
│       ├── App.kt                     # Root: theme + animated navigation
│       ├── ui/
│       │   ├── compose/
│       │   │   ├── Screen.kt              # Pantalla enum + BotonVolver
│       │   │   ├── ScreenPrincipal.kt     # Home menu
│       │   │   ├── ScreenInfo.kt          # Disks, packages, machine and health
│       │   │   ├── ScreenLanzadores.kt    # .desktop launchers
│       │   │   ├── Screen3Apps.kt         # Third-party apps (GitHub)
│       │   │   ├── ScreenTools.kt         # Script launcher
│       │   │   └── ScreenConfiguracion.kt # Language, theme and scale
│       │   ├── ulxComponentes/        # MenuSelector, Grafica, BarraScroll and DialogoAviso
│       │   └── ulxLib/                # All the logic (see Map of modules)
│       └── composeResources/          # logo, etc.
├── ulxTools/              # System tools (see ulxTools/README.md)
└── gradle/                # Version catalog (libs.versions.toml)
```

### Map of modules

The separation is strict: **`ui.compose` only draws** (Compose screens) and
**`ui.ulxLib` holds all reusable logic**. The screens import from `ulxLib`, never the
other way around, so testing the logic requires opening no window at all.

**`ui/compose/` — Screens (UI only):**

| File | What it draws |
|---|---|
| `Screen.kt` | Navigation `Pantalla` enum + `BotonVolver` button |
| `ScreenPrincipal.kt` | Home menu |
| `ScreenInfo.kt` | Disks, packages, machine and health checks |
| `ScreenLanzadores.kt` | `.desktop` launchers: create, list, edit and delete |
| `Screen3Apps.kt` | Third-party apps: notice banner + legal dialog listing the licences, rows with state and licence, linked repo, install/update/run/**remove** buttons (with confirmation) and progress bar |
| `ScreenTools.kt` | Script list: run, add, remove and their dialogs |
| `ScreenConfiguracion.kt` | Language, theme and scale |

> Pre-existing exception: `ScreenInfo.kt` also carries its own system-query logic
> (`getDiskInfo()` reading `lsblk`, `quickCheck()`/`deepCheck()` via `pkexec`,
> `detectPackageManager()`) instead of living in `ulxLib`. It is the only place where
> the UI does system work on its own.

**`ui/ulxLib/` — Logic:**

| File | Responsibility | Key functions |
|---|---|---|
| `ulxScripts.kt` | Script launching | `buildCommand()` (command per extension), `needsExecuteBit()`, `openScriptInTerminal()` (terminal with readable output at the end), `openScriptDirect()` (GUI apps **without** terminal), `pickScriptFile()` (kdialog → zenity → JFileChooser) |
| `ulxDB.kt` | Persistence: SQLite at `~/.config/ulx/LinuxHelm/lh.db` | `connect()` + column migrations (also triggers tool deployment), `upsertScript()` / `deleteScript()` / `getAllScripts()`, key-value settings |
| `ulxDespliegue.kt` | **File creation/moves at startup** (base write paths for everything the app writes to disk) | Base write paths (`configDir`, `tools/`, `3apps/`, staging), `seedSystemTools()` (deploys `ulxTools/` on every launch: extract → discover → copy with `+x` → prune), `extractResourceTree()` (tree from disk in dev or from inside the packaged JAR), `herramientaEnTools()` |
| `ulxSystemTools.kt` | Tool discovery (pure, testable functions; **read-only**) | Recursive `discoverTools()`, `findMainExecutable()`, minimal JSON parsers (`jsonStringField` / `jsonBoolField`) |
| `ulxCatalogo3Apps.kt` | **Editable catalogue** of third-party apps: the only file the user touches to add programs | `catalogo3Apps` (a list of `AppCatalogo`: `id`, `repo` as `owner/name`, `patronAsset` (regex), `tipo`, `nombre`, `descripcion`, `licencia` (SPDX) and optional `selectorAsset`); sample bauh entry |
| `ulx3Apps.kt` | Logic of the Third-party apps screen (GitHub) | `consultarUltimaRelease()` (GitHub API with a 30-min cache, stale cache as a safety net), `parseReleaseGitHub()`, `elegirAsset()` (regex or `selectorAsset`), `estado3Apps()` (NotInstalled/Installed/UpdateAvailable), `descargarYInstalar()` (`.part` → `+x` → `instalada.json` → `limpiarVersionesAnteriores()`, which deletes the previous version because the asset name embeds it), `desinstalarApp()` (deletes the whole `3apps/<id>/` folder without touching the cache), `urlRepositorio()` (URL of the repository page, for the row's hyperlink), `ejecutarApp()` (retry with `APPIMAGE_EXTRACT_AND_RUN=1`) |
| `ulxSysInfo.kt` | Machine data (the Machine card on Information) | Pure parsers for `/proc` (cpuinfo, meminfo, uptime, loadavg), `/etc/os-release` and the thermal zones in `/sys/class/thermal`; `leerEquipo()`, `formatUptime()`, `formatRam()` |
| `ulxSettings.kt` | Global settings (language, theme, scale) with an in-memory cache | `loadAndApply()` before the first paint (no flicker); the scale is observable and rescales the UI live |
| `ulxLang.kt` / `ulxLangManager.kt` | UI strings (i18n: EN, ES, ZH, PT) | `applySaved(lang)` + `setEnglish()` / `setSpanish()` / `setChinese()` / `setPortuguese()` |
| `ulxColor.kt` / `ulxColorManager.kt` | Observable palette and themes | `setLight()` / `setDark()` / `colorScheme()`; screens never create a `Color()` by hand |

Covered by the tests: `UlxScriptsTest` (launching), `UlxSystemToolsTest` and
`UlxSysInfoTest` (parsers), `UlxDesktopTest` (`.desktop` parsing), `Ulx3AppsTest`
(GitHub releases, asset selection and install state) and `SharedCommonTest` /
`SharedLogicDesktopTest`.

### Navigation

The navigation state lives at the root (`App.kt`) as a `mutableStateOf` of the
`Pantalla { Principal, Info, Lanzadores, Apps, Tools, Configuracion }` enum. `AnimatedContent` transitions
between screens (the new one slides in from the right with a fade, the old one slides
left). The home screen receives `onNavigate`, the secondary ones only `onVolver` (back):
so no secondary screen knows where it returns to, the whole flow is controlled from the
root.

### Persistence: SQLite

All persistent state uses a **single SQLite database** at
`~/.config/ulx/LinuxHelm/lh.db` (XDG config standard), managed by the `ulxDB` object
(pure JDBC, every call is blocking → always from `Dispatchers.IO`).

SQLite was chosen over JSON for **atomic writes** (no half-corrupted file if the app
closes at a bad moment) and for having a single source of truth.

Tables:

```sql
scripts (id, name, description, website, path UNIQUE, deletable, terminal)
settings (key PRIMARY KEY, value)
```

- **`scripts`**: user scripts (`deletable = 1`) and bundled tools (`deletable = 0`;
  the UI hides the trash and the `DELETE` itself checks it too, double protection).
  `path` with `UNIQUE` + `ON CONFLICT DO UPDATE` makes "re-adding" the same file serve
  as a way to **edit** name/URL/no-terminal without a separate edit screen.
- **`terminal`**: how it launches — `1` in a system terminal (the default, for
  prompts/sudo/stdin) and `0` for **graphical** (GUI) apps, launched directly with no
  terminal window. Declared by each tool in its `metadata.json` (`"terminal": false`)
  or by the user via the checkbox when adding the script.
- **`settings`**: key-value store for preferences (`lang`, `theme`, `escala`). **Stable keys** are
  saved (`"dark"`, `"Español"`…), never translated labels, so switching language never
  breaks interpretation of the stored value.
- There is a manual **column migration** (`PRAGMA table_info` + `ALTER TABLE`) because
  `CREATE TABLE IF NOT EXISTS` does not add columns to existing tables (that is how
  `deletable` and `terminal` reached databases from earlier versions).

### System tools

Each tool lives in `ulxTools/<name>/` with its executable and a mandatory
`metadata.json` (`name`, `description`, `website`, plus optional `terminal`). `shared/build.gradle.kts` copies
every folder **into the JAR** as a resource tree under the `ULXTools/` prefix
(`jvmProcessResources`). At runtime, `ulxDespliegue.seedSystemTools()` (called
from `ulxDB.connect()`):

1. Extracts the resource tree to a staging folder
   (`~/.config/ulx/LinuxHelm/.ulx-staging`).
2. Discovers the valid tools (executable + `metadata.json`; the main one is the file
   matching the folder name).
3. Copies **only the executables** to `~/.config/ulx/LinuxHelm/tools/` (flat, `+x`).
4. Registers them in the database with `deletable = 0` and their metadata (upsert,
   idempotent).
5. Prunes tools that no longer exist and cleans up the legacy `ULX Tools/` folder from
   older versions.

It is re-deployed **on every launch**, so updating the app always leaves the tools at
their latest version. Traveling in the classpath, it works the same with `run`, a `.deb`,
an AppImage or a tar.gz, with no need for the `ulxTools/` folder on disk. How to add a
new tool: [`ulxTools/README.md`](./ulxTools/README.md).

### Third-party apps (editable catalogue)

The **Apps** screen queries GitHub's public API, shows the latest release of every
repository in the catalogue, lets you **install its `.AppImage`** with a progress
bar and **run it** (or update it) from the app itself: no installer, no terminal,
no root.

- **Where they are stored**: `~/.config/ulx/LinuxHelm/3apps/<id>/` — the binary
  with `+x` plus an `instalada.json` (`{"tag":…,"asset":…}`) recording what is
  installed. **Not** `tools/`: that folder remains only for LinuxHelm's bundled
  system tools.
- **How to add a program**: the catalogue ships **empty on purpose**; add an
  entry to `catalogo3Apps` (file `ulxCatalogo3Apps.kt`) and rebuild:

```kotlin
AppCatalogo(
    id = "bauh",                                  // unique: it is the folder in 3apps/
    repo = "vinifmor/bauh",                       // owner/repo on GitHub
    patronAsset = """^bauh-.*-x86_64\.AppImage$""", // regex over the asset name
    nombre = "bauh",                              // optional
    descripcion = "Graphical package manager",    // optional
    licencia = "Zlib",                           // SPDX: required in practice
)
```

- `patronAsset` must **pin the architecture** (`x86_64`, `aarch64`…): a loose
  pattern can download the wrong asset.
- `selectorAsset` (a `(List<AssetGitHub>) -> AssetGitHub?` function) replaces the
  regex when the repository is odd and the asset must be picked by hand.
- `tipo` is `APPIMAGE` for now; other formats are planned but not implemented.
- **The asset name changes on every release** (it embeds the version): that is
  why the regex uses `.*`. After installing or updating, the previous version is
  deleted, so `3apps/<id>/` only ever holds the current binary —never a
  `.part`— and running always points at the file `instalada.json` records.
- The query is cached for **30 minutes** in `3apps/.cache/` (GitHub's anonymous
  API allows 60 requests/hour) and, when offline, the stale cache serves as the
  last known version.
- If the AppImage fails to start for missing `libfuse2`, it retries with
  `APPIMAGE_EXTRACT_AND_RUN=1`.
- `licencia` is the project's **SPDX** identifier (`"Zlib"`, `"GPL-3.0"`,
  `"AGPL-3.0"`…): GitHub shows it on the repository page. It is rendered on the
  row and in the screen's **legal notice** (alongside the third-party notice);
  when omitted, the row warns that it is not stated.

### Script execution

`ulxScripts.kt` builds the command according to the extension (`bash` / `java -jar` /
`python3` / direct execution) and launches it in a **system terminal** with
`ProcessBuilder`. Why a terminal instead of a background process? So the user can
interact: prompts, stdin and the `sudo` password (asked by the terminal itself).

- **No terminal when not needed** (`terminal = false`): GUI applications are launched
  directly with `openScriptDirect()` — no terminal window — and the UI warns if the
  process fails to even start. Declared in the system tool's `metadata.json`, or via
  the checkbox in the "Add script" dialog for user scripts (BD `terminal` column).
- List of known terminals from most to least likely, with two invocation styles: those
  taking the command as a string after `-e` (gnome-terminal, xfce4-terminal…) and those
  taking separate argv (konsole, xterm, kitty…).
- The `PATH` is scanned without spawning subprocesses; if no terminal is found, the UI
  warns.
- The inner command chains: run → capture `$?` → print the exit code on failure →
  `read -n1` to keep the terminal open. The whole line is passed through `shellQuote`
  (single quotes) so paths with spaces or `$` don't break.
- Working directory = the file's folder.

### File picker (native dialog)

`pickScriptFile()` (`ulxScripts.kt`) tries, in order:

1. **`kdialog --getopenfilename`** (KDE): the native Qt dialog, the same look as
   Dolphin.
2. **`zenity --file-selection`** (GNOME and others): the native GTK dialog.
3. **`JFileChooser`** with the GTK look and a screen-relative size (last resort).

kdialog and zenity are separate processes: the answer comes back through their
**stdout** (the chosen path) and **exit code** (0 = accepted, 1 = cancelled), with no
D-Bus and no signals. Cancelling never opens the next dialog.

> Why not the XDG Desktop Portal (`gdbus` + `dbus-monitor`): verified on the real bus
> that the `Request.Response` signal is delivered in *unicast* to the `gdbus` process
> that made the call — which dies right after returning the object path — so no
> external listener can ever receive it and the app would wait forever. With CLI tools,
> that route is unworkable.

### UI scale (HiDPI)

The scale (100–200%) is stored in `settings` (`escala`) as a percentage; the UI turns
it into a factor (`"150%"` → 1.5). `main.kt` creates the fixed 1150×760 dp window
**multiplied by the scale**, and `App.kt` provides `LocalDensity` with
`Density(density * escala, fontScale)`. In Compose, sp→px is computed as
`sp × fontScale × density`, so a uniform factor on `density` scales the whole UI with
no double scaling. It is observable, so the change is live.

### Theme and colors

- `ulxColor`: **all** app colors as variables backed by `mutableStateOf`, making them
  observable in composition: switching theme repaints the UI by itself, without
  restarting the window. Screens never create a `Color(...)` by hand.
- `ulxColorManager`: the **single source of truth** for each palette's values
  (light/dark) and translator to a Material 3 `ColorScheme`, so buttons, fields and
  dialogs use the app palette instead of M3's default purple.
- Semantic colors (`exito`/success, `aviso`/warning, `error`, `desconocido`/unknown)
  drive the disk health traffic lights.

### Scrolls with a visible bar

Any area whose content might not fit the window —a whole screen, panels with
`heightIn(max = …)` and **dialog bodies**— uses `ColumnConBarra`
(`ui/ulxComponentes/BarraScroll.kt`): a drop-in replacement for `Column` that
takes the same modifier (with its own `verticalScroll(state)` inside, so the scroll
behaviour does not change) and overlays a scrollbar on the right edge. The bar
**only appears when the content overflows**, can be dragged with the mouse (the
wheel already drives the normal scroll) and uses the `ulxColor` palette, so it
follows the theme. It is hand-drawn in `commonMain`: Compose Multiplatform's native
`VerticalScrollbar` lives in `skikoMain` and is not visible from the screens.

### Internationalization

`ulxLang` holds every string as variables defaulting to English; `ulxLangManager`
reassigns them with `setSpanish()`, `setChinese()`, `setPortuguese()`… The **storage
keys** are the fixed selector literals (`"English"`, `"Español"`,
`"中文 (zhōngwén)"`, `"Português"`), which are never translated.

### Startup settings (no flicker)

`main.kt` calls `ulxSettings.loadAndApply()` **before** creating the window: the
database is read once at startup and cached in memory (no SQLite queries inside
compositions). When settings change on the Settings screen,
`saveLang`/`saveTheme`/`saveEscala` update the cache + apply + persist on IO.

### System information

- `getDiskInfo()` runs `lsblk -b -P` and parses the output (including lsblk's `\x20`
  escapes), filters partition tables (EFI by GUID, swap, RAID, LVM, `/boot`…), and
  computes real usage with `File.totalSpace`/`usableSpace` when the drive is mounted.
- `quickCheck` (no root): kernel error counters via
  `/sys/fs/ext4/<dev>/errors_count` and `/sys/fs/btrfs/<uuid>/devinfo/*/error_stats`,
  plus read-only mount detection (`/proc/self/mounts`).
- `deepCheck` (with `pkexec`, read-only): a filesystem-dependent command, interpreting
  both exit codes and output text (e.g. `ntfs-3g.probe` codes 3/4/5 = damaged /
  hibernated / dirty).
- The **Machine** card (`ulxLib/ulxSysInfo.kt`): pure text parsers over
  `/proc/cpuinfo`, `/proc/meminfo`, `/proc/uptime`, `/proc/loadavg`, `/etc/os-release`
  and the thermal zones in `/sys/class/thermal` (readings outside the plausible range
  are discarded and the hottest per sensor wins, since a CPU exposes several zones). No
  processes and no dependencies: files read on `Dispatchers.IO` and formatted
  locale-free (`formatUptime` → "2d 14:03:55", `formatRam` → "7.6 GB / 15.5 GB (49 %)").

---

## Tests

```bash
./gradlew :shared:jvmTest
```

Tests live in `shared/src/commonTest` and `shared/src/jvmTest`: `SharedCommonTest`,
`SharedLogicDesktopTest`, `UlxScriptsTest` (script launching), `UlxSysInfoTest`
(`/proc`, `/etc/os-release`, temperatures…), `UlxSystemToolsTest` (system-tool
metadata and deployment), `BarraScrollTest` (scrollbar drag maths), `UlxDesktopTest`
(`.desktop` parsing/rewriting, XDG icon resolution and real PNG/SVG decoding) and
`Ulx3AppsTest` (GitHub release parsers, asset selection via regex or
`selectorAsset`, install states, reading of `3apps/`, previous-version cleanup
and uninstall — all without network). 88 tests in total.
