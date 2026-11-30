> ### [Documentation in english](README_EN.md)

# ulxDotDesktopCreator

Aplicación gráfica (Tkinter) para **crear accesos directos `.desktop` para cualquier archivo**,
instalados **solo para tu usuario** o **para todos los usuarios** del sistema.

Muchos programas vienen "sueltos" (un ejecutable descargado, un script propio, un binario
compilado a mano) y no aparecen en el menú de aplicaciones. Esta herramienta hace el trabajo
completo: **elige el archivo, escribe el `.desktop`, copia el icono y refresca el menú**
(instalación de usuario), para que el programa salga en él con su nombre y su icono.

La interfaz está **en español por defecto** y tiene un botón para cambiarla a inglés (y
vuelta).

---

## ¿Qué hace?

1. **Selecciona** un archivo (`Seleccionar archivo…`) con el diálogo nativo del escritorio
   (`zenity` o `kdialog` si existen; si no, el de `tkinter`).
2. **Rellena el nombre** en el menú con el nombre del archivo (editable: es el `Name=` del
   `.desktop`).
3. **Elige dónde instalarlo**:
   - *Solo para mi usuario* → `~/.local/share/applications/` (sin pedir contraseña).
   - *Para todos los usuarios* → `/usr/share/applications/` (pide contraseña con `pkexec`).
4. **Elige una imagen** para el icono (opcional): PNG, SVG, JPG, XPM o ICO. Si no eliges
   ninguna, se usa el icono por defecto embebido (`DefaultDotDesktop.png`).
5. **Confirma** y la herramienta escribe el `.desktop`, copia el icono a su carpeta
   permanente y, si es para tu usuario, refresca el menú.

---

## ¿Cómo funciona?

### Selector de archivos

`pick_file()` prueba, por este orden:

| Origen | Cuándo se usa |
|---|---|
| `zenity --file-selection` | Si está instalado (escritorios GNOME/XFCE) |
| `kdialog --getopenfilename` | Si está instalado (escritorio KDE) |
| `filedialog` de `tkinter` | Último recurso: siempre disponible |

Los diálogos se lanzan con `clean_env()`, que restaura `LD_LIBRARY_PATH` (PyInstaller la
modifica y los programas del sistema se quejarían).

### El `.desktop` generado (`build_entry()`)

```ini
[Desktop Entry]
Type=Application
Version=1.0
Name=Mi Programa
Exec=...
Icon=...
Terminal=false
Categories=Utility;
```

- Si el archivo **tiene permiso de ejecución**, `Exec=` apunta directamente a él.
- Si **no lo tiene** (un `.pdf`, un script sin `+x`…), se abre con `xdg-open <archivo>`.
- `Exec=` se entrecomilla y escapa según la spec de entrada de escritorio: `\`, `"`, `` ` ``,
  `$` y `%` (este último como `%%`), con el doble nivel de escape que pide la norma
  (`exec_arg()`), así que las rutas con espacios o caracteres raros no rompen el lanzador.
- El nombre se limpia de saltos de línea; el **nombre del fichero** `.desktop` se deriva del
  nombre con `sanitize_id()`: minúsculas y solo `a-z0-9._-` (ej. `Mi Programa 2!` →
  `mi-programa-2.desktop`).

### Instalación de usuario

- Crea `~/.local/share/applications/` si no existe.
- **Copia** la imagen del icono a `~/.local/share/icons/desktop-entry-creator/<id>.<ext>` y
  el `Icon=` apunta a esa copia (no a la imagen original: si luego borras o mueves la
  imagen, el acceso sigue funcionando).
- Escribe el `.desktop` con permisos `755` y ejecuta `update-desktop-database` para que el
  menú se entere al momento.

### Instalación global (`pkexec`)

- El `.desktop` se genera primero en un directorio temporal y después se copia con **una
  única** llamada a `pkexec` (un solo diálogo de contraseña para archivo + icono).
- Dentro del script las rutas van como **argumentos posicionales `$1..$4`**, no interpoladas
  en el texto del shell: no hay posibilidad de inyección aunque el nombre lleve comillas,
  `$` o `;`:

  ```sh
  install -Dm644 "$1" "$2" && install -Dm644 "$3" "$4"
  ```
- `Icon=` apunta a `/usr/share/pixmaps/<id>.<ext>`.
- A diferencia de la instalación de usuario, aquí **no** se ejecuta
  `update-desktop-database` (se haría como root además): el menú se refresca solo cuando tu
  escritorio lo detecta.
- Si falla, el código se traduce a un mensaje entendible:
  `126`/`127` → *autorización cancelada o denegada*; cualquier otro → *pkexec falló* con el
  detalle; si no existe `pkexec` → aviso de que hace falta `polkit`.

### Icono

| Caso | Resultado |
|---|---|
| Eliges una imagen | Se copia y se usa como `Icon=` (ruta absoluta de la copia) |
| No eliges ninguna | Icono por defecto embebido `DefaultDotDesktop.png` |
| Ni siquiera eso (fuente sin PNG) | Genérico del tema: `application-x-executable` |

Formatos aceptados: `png`, `svg`, `jpg`, `jpeg`, `xpm`, `ico`.

### Avisos y confirmación

- Si el archivo está en `/home` y eliges la instalación **global**, aparece un aviso en rojo:
  los demás usuarios no podrán leerlo.
- Antes de instalar se muestra un diálogo de confirmación con el archivo, el nombre y el
  destino exacto (`~/.local/share/applications/<id>.desktop` o
  `/usr/share/applications/<id>.desktop`).
- El botón `Continuar` solo se activa cuando hay archivo y el nombre no está vacío.

### Interfaz bilingüe

Todos los textos viven en `STRINGS` (claves `es` y `en`); la app arranca en **español** y el
botón de la cabecera alterna `English` ⇄ `Español`. El último mensaje de estado se guarda
(clave + parámetros + color) y se vuelve a pintar al cambiar de idioma, así que no se pierde
el resultado de la última instalación.

---

## Requisitos

- Linux con **entorno gráfico** (X11/Wayland) y `glibc ≥ 2.17` (cualquier distro de los
  últimos ~12 años; ⚠️ no vale Alpine/musl).
- Para ejecutar el binario: **nada más** (Python y Tk van dentro del propio binario).
- **`pkexec`** (policykit) — solo para la instalación global; la de usuario no lo necesita.
- Opcionales: `zenity` o `kdialog` (diálogo de archivos nativo) y `update-desktop-database`
  (`desktop-file-utils`) — si faltan, la app funciona igual (usar el diálogo de `tkinter` y
  sin refrescar la caché).
- Solo si prefieres lanzarlo con Python: `python3` con `tkinter`
  (`sudo apt install python3-tk`).

---

## Uso

### Con el binario (recomendado para repartir)

```bash
./build.sh                      # compila (PyInstaller, solo la 1ª vez tarda)
./dist/ulxDotDesktopCreator     # arranca la GUI (UN solo fichero, autocontenido)
```

Para dárselo a alguien basta con **el ejecutable solo** (Python, Tk y los 2 PNG van
embebidos; no hace falta `_internal/` ni nada más):

```bash
cp dist/ulxDotDesktopCreator / donde-quieras/
```

### Con el código fuente

```bash
python3 main.py
```

### Secciones de la interfaz

| Elemento | Efecto |
|---|---|
| `Seleccionar archivo…` | Abre el diálogo y rellena el nombre del menú |
| `Nombre en el menú` | Texto `Name=` del `.desktop` (el fichero se deriva de él) |
| `Solo para mi usuario` / `Para todos los usuarios` | Destino de la instalación |
| `Elegir imagen…` / `Quitar` | Icono opcional (o volver al por defecto) |
| `Continuar` | Confirma e instala (pide contraseña si es global) |
| Botón `English` / `Español` | Cambia el idioma de toda la interfaz |

### Ejemplo de sesión

```
[Seleccionar archivo…]  →  eliges /opt/miapp/miapp
   (el nombre se rellena solo: "miapp")

   Instalación:  ○ Solo para mi usuario   ◉ Para todos los usuarios

[Elegir imagen…]  →  /opt/miapp/logo.png

[Continuar]

Confirmar instalación
Archivo: /opt/miapp/miapp
Nombre: miapp
Se creará: /usr/share/applications/miapp.desktop

¿Continuar?  →  Sí
   (diálogo de pkexec: contraseña de administrador)

✓ Creado: /usr/share/applications/miapp.desktop
```

Errores traducidos que puedes ver:

```
✗ El archivo ya no existe: /opt/miapp/borrado
✗ No se encontró pkexec. Instala polkit para usar la instalación global.
✗ Autorización cancelada o denegada.
✗ pkexec falló (código 1).
  install: no se puede crear el fichero '/usr/share/applications/…': Permiso denegado
```

---

## Comportamiento y notas

- **Root solo para el global**: instalar solo para tu usuario no pide contraseña nunca;
  solo `pkexec` al elegir *Para todos los usuarios*.
- **El icono se copia, no se referencia**: ni en usuario ni en global el `Icon=` apunta a
  una copia fija (`~/.local/share/icons/desktop-entry-creator/` o `/usr/share/pixmaps/`),
  así que puedes borrar o mover la imagen original sin romper el acceso.
- **Una sola petición de contraseña** en la instalación global: el `.desktop` y el icono se
  copian en la misma llamada a `pkexec`.
- **El nombre del fichero se normaliza, el `Name=` no**: `sanitize_id()` solo afecta al
  nombre del `.desktop`; el nombre que ves en el menú es el que escribiste (sin más cambios
  que quitarle los saltos de línea).
- **Archivos no ejecutables**: se abren con `xdg-open`, así que también sirve para crear
  accesos a documentos, imágenes o scripts sin `+x`.
- **Si falta `update-desktop-database`** no pasa nada: el `.desktop` queda escrito y el
  menú se actualizará en el siguiente inicio de sesión.
- **La app no toca nada más**: no modifica `/opt`, no borra ficheros, no cambia permisos
  más allá de escribir sus dos ficheros de destino.

---

## Consejos

1. **Para una instalación global, mueve antes el archivo** a una ruta que todos puedan
   leer (`/opt/miapp/`, `/usr/local/bin/…`). Si se queda en `/home/usuario/`, la propia app
   te avisa en rojo porque el resto de usuarios no podrán abrirlo.

2. **Para repartir la app a un cliente**: `build.sh` imprime la orden exacta
   (`tar czf …`) — el cliente solo descomprime y ejecuta, sin instalar Python ni nada.

3. **Quieres cambiar el logo o el icono por defecto**: sustituye `AppLogo.png` o
   `DefaultDotDesktop.png` en el fuente y recompila (`./build.sh`) — con `--onefile` van
   embebidos en el binario, ya no son ficheros sueltos que se puedan cambiar sin recompilar.

4. **El `.desktop` resultante es texto plano**: puedes editarlo a mano
   (`~/.local/share/applications/<id>.desktop`) para añadir `Comment=`, `Categories=` o
   argumentos extra a `Exec=`.

5. **Lanzamiento cómodo desde terminal** (symlink, probado que funciona):

   ```bash
   ln -s /ruta/ulxDotDesktopCreator/dist/ulxDotDesktopCreator ~/.local/bin/
   ```

---

## Estructura de la herramienta

| Archivo / sección | Función |
|---|---|
| `main.py` (539 líneas) | Toda la aplicación |
| ├ `STRINGS` / `t()` | Textos de la interfaz en `es` y `en` (arranca en español) |
| ├ `pick_file()` | Selector de archivos: `zenity` → `kdialog` → `tkinter` |
| ├ `build_entry()` / `exec_arg()` | Escribe el `.desktop` y escapa `Exec=` según la spec |
| ├ `sanitize_id()` | Convierte el nombre en un id de fichero seguro |
| ├ `install()` | Instala en usuario o global (copia icono + `.desktop`) |
| ├ `run_pkexec()` | Única llamada a `pkexec` con `$1..$4` (sin inyección de shell) |
| ├ `refresh_desktop_db()` | `update-desktop-database` (opcional, errores ignorados) |
| ├ `resource_path()` | Lee los PNG de `sys._MEIPASS` dentro del binario |
| └ `App` (clase `tk.Tk`) | GUI: 3 pasos, aviso `/home`, confirmación y estado |
| `build.sh` (104 líneas) | Compila el binario con PyInstaller (onefile, autocontenido) usando el Python del sistema |
| `AppLogo.png` | Logo de la ventana y de la cabecera (va embebido en el binario) |
| `DefaultDotDesktop.png` | Icono por defecto de los accesos creados (va embebido) |
| `metadata.json` | Metadatos de la herramienta para LinuxHelm |
