package com.example.linuxhelm.ui.ulxLib

/**
 * Objeto para manejar el lenguaje de la aplicacion
 *
 * Los nombres de las variables están en castellano pero se inicializa en Inglés.
 */
object ulxLang {
    var Inicio = "Home"
    var Informacion = "Information"
    var Herramientas = "Tools"
    var Configuracion = "Configuration"
    var VerSitio = "Check site"
    var PackageManager = "Package manager"
    var NoPackageManagerFound = "No package manager found"
    var DetectedStorageDrives = "Detected storage drives"
    var Montado = "Mounted"
    var NoMontado = "Unmounted"
    var EnUso = "Used"
    var Idioma = "Language"
    var Tema = "Theme"
    var Claro = "Light"
    var Oscuro = "Dark"
    var Escala = "Interface scale"
    // Dashboard (pantalla principal): tarjetas en vivo y gráficas
    var Actividad = "Recent activity"
    var SinDatos = "No data yet"
    // ScreenTools
    var AniadirScript = "Add script"
    var Aniadir = "Add"
    var Nombre = "Name"
    var SitioWeb = "Website (optional)"
    var SinScripts = "No scripts added yet"
    var Buscar = "Search"
    var SinResultados = "No matches found"
    var Favorito = "Favorite"
    var ArchivoNoEncontrado = "File not found at the registered path"
    var SinPermisoEjecucion = "The file has no execute permission (+x)"
    var Quitar = "Remove"
    var Ejecutar = "Run"
    var Cerrar = "Close"
    var SinTerminal = "No terminal emulator found"
    var SinTerminalDetalle = "Install a terminal (gnome-terminal, konsole, xterm…) to run scripts"
    var TerminalSalioCon = "finished with exit code"
    var TerminalPulsaTecla = "Press any key to close"
    var SinTerminalOpcion = "Run without terminal (GUI applications)"
    var ErrorAlEjecutar = "Could not start the program"
    var ErrorAlEjecutarDetalle =
        "It may not be an executable that works on this system (architecture, dependencies…)."
    // ScreenInfo — tarjeta "Equipo"
    var Equipo = "Machine"
    var Cpu = "CPU"
    var Nucleos = "cores"
    var Carga = "Load"
    var Ram = "RAM"
    var Temperaturas = "Temperatures"
    var TiempoEncendido = "Uptime"
    var Kernel = "Kernel"
    var Sistema = "System"
    var Escritorio = "Desktop"
    var Cargando = "Loading…"
    // ScreenLanzadores (gestor de accesos directos del menú)
    var Lanzadores = "Menu shortcuts"             // título de la pantalla
    var LanzadoresCorto = "Launchers"             // etiqueta del rail (corta)
    var Crear = "Create"
    var Editar = "Edit"
    var Guardar = "Save"
    var Borrar = "Delete"
    var Recargar = "Reload"
    var Comentario = "Comment"
    var EtiquetaExec = "Command"
    var EtiquetaIcono = "Icon"
    var EtiquetaCategorias = "Categories"
    var OrigenUsuario = "User"
    var OrigenSistema = "System"
    var SinLanzadores = "No shortcuts found"
    var EdicionInvalida = "The name cannot be empty"
    var EditadoOk = "Changes saved"
    var EditadoError = "Could not save the changes"
    var EditadoCancelado = "Save cancelled (no permission)"
    var BorradoOk = "Shortcut deleted"
    var BorradoError = "Could not delete the shortcut"
    var BorradoCancelado = "Delete cancelled (no permission)"
    var BorradoConfirmar = "The shortcut file will be deleted:"
    var PediraContrasena = "You will be asked for the administrator password."
    // "Crear" lanza la herramienta de serie ulxDotDesktopCreator
    var SinHerramientaCrear = "Creation tool not found"
    var SinHerramientaCrearDetalle =
        "ulxDotDesktopCreator is not installed in this application."
    // Screen3Apps (apps de terceros instaladas desde GitHub)
    var AppsTerceros = "Third-party apps"          // título de la pantalla
    var AppsTercerosCorto = "3apps"                // etiqueta del rail (corta)
    var Instalar = "Install"
    var Actualizar = "Update"
    var NoInstalada = "Not installed"
    var Instalada = "Installed"
    var Actualizable = "Update available"
    var Descargando = "Downloading…"
    var SinCatalogo3Apps =
        "The catalog is empty: add apps in ulxCatalogo3Apps.kt"
    var ErrorConsultaGitHub = "Could not fetch the latest version from GitHub"
    var ErrorDescarga = "The download failed"
    var ErrorTipoPaquete = "This package type is not supported yet"
    // Aviso de apps de terceros, aviso legal y licencias
    var AppsTercerosAviso =
        "Third-party apps: downloaded from GitHub, not affiliated with or reviewed by LinuxHelm."
    var AvisoLegal = "Legal notice"
    var AvisoLegalCuerpo =
        "These are third-party applications: LinuxHelm only downloads them from the official " +
            "repository listed in the catalogue and runs them on your machine. It neither " +
            "develops nor reviews them and has no affiliation with their authors. Each program " +
            "is distributed under its own project's licence (listed below); complying with it " +
            "is your responsibility. They are provided as is, without warranty of any kind: " +
            "LinuxHelm is not liable for damage, data loss or any other issue arising from " +
            "their use. Trademarks and names belong to their respective owners."
    var Licencias = "Licence of each app in the catalogue:"
    var Licencia = "Licence"
    var LicenciaNoInformada = "not stated"
    // Desinstalar una app
    var Eliminar = "Remove"
    var EliminarConfirmar =
        "Remove this app from your machine? Its folder and files under 3apps/ are deleted; " +
            "you can install it again whenever you want."
    var Eliminada = "App removed."
    var ErrorEliminar = "Could not delete the app folder."
}
