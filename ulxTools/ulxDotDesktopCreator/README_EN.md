> ### [Documentacion en español](README.md)

# ulxDotDesktopCreator

A Tkinter GUI application to **create `.desktop` shortcuts for any file**, installed
**for your user only** or **for all users** on the system.

Many programs come "loose" (a downloaded executable, your own script, a hand-compiled
binary) and never show up in the applications menu. This tool does the whole job:
**it picks the file, writes the `.desktop`, copies the icon and refreshes the menu**
(user installation), so the program appears in it with its name and icon.

The interface is **in Spanish by default** and has a button to switch it to English (and
back).

---

## What does it do?

1. **Selects** a file (`Select file…`) using the desktop's native dialog (`zenity` or
   `kdialog` if present; otherwise the `tkinter` one).
2. **Fills in the menu name** from the file name (editable: it becomes the `Name=` of the
   `.desktop`).
3. **Chooses where to install it**:
   - *Only for my user* → `~/.local/share/applications/` (no password asked).
   - *For all users* → `/usr/share/applications/` (asks for a password via `pkexec`).
4. **Picks an image** for the icon (optional): PNG, SVG, JPG, XPM or ICO. If you pick none,
   the embedded default icon is used (`DefaultDotDesktop.png`).
5. **Confirms** and the tool writes the `.desktop`, copies the icon to its permanent folder
   and, if it is for your user, refreshes the menu.

---

## How does it work?

### File picker

`pick_file()` tries, in this order:

| Source | When it is used |
|---|---|
| `zenity --file-selection` | If installed (GNOME/XFCE desktops) |
| `kdialog --getopenfilename` | If installed (KDE desktop) |
| `tkinter` `filedialog` | Last resort: always available |

Dialogs are launched with `clean_env()`, which restores `LD_LIBRARY_PATH` (PyInstaller
modifies it and system programs would complain).

### The generated `.desktop` (`build_entry()`)

```ini
[Desktop Entry]
Type=Application
Version=1.0
Name=My Program
Exec=...
Icon=...
Terminal=false
Categories=Utility;
```

- If the file **is executable**, `Exec=` points straight at it.
- If it is **not** (a `.pdf`, a script without `+x`…), it is opened with `xdg-open <file>`.
- `Exec=` is quoted and escaped per the desktop entry spec: `\`, `"`, `` ` ``, `$` and `%`
  (the latter as `%%`), with the double level of escaping the standard requires
  (`exec_arg()`), so paths with spaces or odd characters don't break the launcher.
- The name is stripped of line breaks; the `.desktop` **file name** is derived from it with
  `sanitize_id()`: lowercase and only `a-z0-9._-` (e.g. `My Program 2!` →
  `my-program-2.desktop`).

### User installation

- Creates `~/.local/share/applications/` if it does not exist.
- **Copies** the icon image to `~/.local/share/icons/desktop-entry-creator/<id>.<ext>` and
  `Icon=` points at that copy (not the original image: if you later delete or move the
  image, the shortcut keeps working).
- Writes the `.desktop` with `755` permissions and runs `update-desktop-database` so the
  menu picks it up immediately.

### Global installation (`pkexec`)

- The `.desktop` is first generated in a temporary directory and then copied with a
  **single** `pkexec` call (one password prompt for both file and icon).
- Inside the script the paths go as **positional arguments `$1..$4`**, not interpolated
  into the shell text: there is no shell injection even if the name contains quotes, `$`
  or `;`:

  ```sh
  install -Dm644 "$1" "$2" && install -Dm644 "$3" "$4"
  ```
- `Icon=` points at `/usr/share/pixmaps/<id>.<ext>`.
- Unlike the user install, `update-desktop-database` is **not** run here (it would need to
  run as root anyway): the menu refreshes whenever your desktop detects the change.
- On failure the exit code is translated into a readable message: `126`/`127` →
  *authorization cancelled or denied*; any other → *pkexec failed* with the details; if
  `pkexec` is missing → a hint that `polkit` is needed.

### Icon

| Case | Result |
|---|---|
| You pick an image | It is copied and used as `Icon=` (absolute path of the copy) |
| You pick none | Embedded default icon `DefaultDotDesktop.png` |
| Not even that (source tree without the PNG) | Theme generic: `application-x-executable` |

Accepted formats: `png`, `svg`, `jpg`, `jpeg`, `xpm`, `ico`.

### Warnings and confirmation

- If the file lives in `/home` and you choose the **global** install, a red warning shows
  up: other users will not be able to read it.
- Before installing, a confirmation dialog shows the file, the name and the exact
  destination (`~/.local/share/applications/<id>.desktop` or
  `/usr/share/applications/<id>.desktop`).
- The `Continue` button is only enabled when a file is selected and the name is not empty.

### Bilingual interface

All texts live in `STRINGS` (keys `es` and `en`); the app starts in **Spanish** and the
header button toggles `English` ⇄ `Español`. The last status message is stored (key +
parameters + color) and re-rendered when the language changes, so the result of the last
installation is not lost.

---

## Requirements

- Linux with a **graphical session** (X11/Wayland) and `glibc ≥ 2.17` (any distro from the
  last ~12 years; ⚠️ Alpine/musl will not work).
- To run the binary: **nothing else** (Python and Tk are inside the binary itself).
- **`pkexec`** (policykit) — only for the global install; the user install never needs it.
- Optional: `zenity` or `kdialog` (native file dialog) and `update-desktop-database`
  (`desktop-file-utils`) — if missing, the app still works (falls back to the `tkinter`
  dialog and skips the cache refresh).
- Only if you prefer running it from source: `python3` with `tkinter`
  (`sudo apt install python3-tk`).

---

## Usage

### With the binary (recommended for distribution)

```bash
./build.sh                      # builds (PyInstaller, slow the first time)
./dist/ulxDotDesktopCreator     # starts the GUI (ONE self-contained file)
```

To hand it to someone, **the executable alone is enough** (Python, Tk and the 2 PNGs are
embedded; no `_internal/` or anything else needed):

```bash
cp dist/ulxDotDesktopCreator /anywhere/
```

### From source

```bash
python3 main.py
```

### Interface sections

| Element | Effect |
|---|---|
| `Select file…` | Opens the dialog and fills in the menu name |
| `Name in the menu` | The `Name=` of the `.desktop` (the file name derives from it) |
| `Only for my user` / `For all users` | Installation target |
| `Choose image…` / `Remove` | Optional icon (or back to the default one) |
| `Continue` | Confirms and installs (asks for the password if global) |
| `English` / `Español` button | Switches the whole interface language |

### Example session

```
[Select file…]  →  you pick /opt/myapp/myapp
   (the name is filled in automatically: "myapp")

   Installation:  ○ Only for my user   ◉ For all users

[Choose image…]  →  /opt/myapp/logo.png

[Continue]

Confirm installation
File: /opt/myapp/myapp
Name: myapp
Will be created: /usr/share/applications/myapp.desktop

Continue?  →  Yes
   (pkexec dialog: administrator password)

✓ Created: /usr/share/applications/myapp.desktop
```

Translated errors you may see:

```
✗ The file no longer exists: /opt/myapp/gone
✗ pkexec not found. Install polkit to use the system-wide installation.
✗ Authorization cancelled or denied.
✗ pkexec failed (code 1).
  install: cannot create regular file '/usr/share/applications/…': Permission denied
```

---

## Behaviour and notes

- **Root only for the global install**: installing for your user alone never asks for a
  password; only `pkexec` when you pick *For all users*.
- **The icon is copied, not referenced**: in both user and global mode `Icon=` points at a
  fixed copy (`~/.local/share/icons/desktop-entry-creator/` or `/usr/share/pixmaps/`), so
  you can delete or move the original image without breaking the shortcut.
- **A single password prompt** on global install: the `.desktop` and the icon are copied in
  the same `pkexec` call.
- **The file name is normalized, `Name=` is not**: `sanitize_id()` only affects the
  `.desktop` file name; the name you see in the menu is the one you typed (the only change
  is removing line breaks).
- **Non-executable files**: they open with `xdg-open`, so the tool also works to create
  shortcuts to documents, images or scripts without `+x`.
- **If `update-desktop-database` is missing** nothing breaks: the `.desktop` is written and
  the menu will refresh on the next login.
- **The app touches nothing else**: it does not modify `/opt`, delete files, or change
  permissions beyond writing its two target files.

---

## Tips

1. **For a global install, move the file first** to a location everyone can read
   (`/opt/myapp/`, `/usr/local/bin/…`). If it stays in `/home/user/`, the app itself warns
   you in red because the other users will not be able to open it.

2. **To distribute the app to a client**: `build.sh` prints the exact command
   (`tar czf …`) — the client just extracts and runs, no Python or anything to install.

3. **Want to change the logo or the default icon**: replace `AppLogo.png` or
   `DefaultDotDesktop.png` in the source and rebuild (`./build.sh`) — with `--onefile`
   they are embedded in the binary, no longer loose files you can swap without rebuilding.

4. **The resulting `.desktop` is plain text**: you can edit it by hand
   (`~/.local/share/applications/<id>.desktop`) to add `Comment=`, `Categories=` or extra
   arguments to `Exec=`.

5. **Comfortable launch from any terminal** (symlink, verified working):

   ```bash
   ln -s /path/to/ulxDotDesktopCreator/dist/ulxDotDesktopCreator ~/.local/bin/
   ```

---

## Tool structure

| File / section | Purpose |
|---|---|
| `main.py` (539 lines) | The whole application |
| ├ `STRINGS` / `t()` | Interface texts in `es` and `en` (starts in Spanish) |
| ├ `pick_file()` | File picker: `zenity` → `kdialog` → `tkinter` |
| ├ `build_entry()` / `exec_arg()` | Writes the `.desktop` and escapes `Exec=` per the spec |
| ├ `sanitize_id()` | Turns the name into a safe file id |
| ├ `install()` | Installs for user or global (copies icon + `.desktop`) |
| ├ `run_pkexec()` | Single `pkexec` call with `$1..$4` (no shell injection) |
| ├ `refresh_desktop_db()` | `update-desktop-database` (optional, errors ignored) |
| ├ `resource_path()` | Reads the PNGs from `sys._MEIPASS` inside the binary |
| └ `App` (`tk.Tk` class) | GUI: 3 steps, `/home` warning, confirmation and status |
| `build.sh` (104 lines) | Builds the binary with PyInstaller (onefile, self-contained) using the system Python |
| `AppLogo.png` | Window and header logo (embedded in the binary) |
| `DefaultDotDesktop.png` | Default icon of the created shortcuts (embedded) |
| `metadata.json` | Tool metadata for LinuxHelm |
