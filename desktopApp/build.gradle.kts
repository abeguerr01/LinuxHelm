import java.io.File
import org.gradle.api.file.RelativePath
import org.gradle.process.CommandLineArgumentProvider
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// Versión de EMPAQUETADO: única fuente = ÚLTIMO TAG GIT (v1, v2…), calculado
// en el build raíz (ver build.gradle.kts de la raíz). Solo metadato del
// paquete (.deb/.rpm); la app no muestra ninguna versión.
val appVersion: String = rootProject.extra["linuxHelmVersion"] as String

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "com.example.linuxhelm.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Rpm)
            // "Linux Helm": jpackage sanea el nombre para el PAQUETE Debian/rpm
            // (no admiten mayúsculas ni espacios → "linux-helm", fichero
            // linux-helm_1.0.0_amd64.deb, instalación en /opt/linux-helm), pero
            // conserva el original para lo visible: el .desktop del menú de
            // aplicaciones muestra "Name=Linux Helm".
            packageName = "Linux Helm"
            packageVersion = appVersion
            // Módulos AÑADIDOS al runtime recortado (jlink). Compose Desktop solo
            // empaqueta 7 módulos por defecto (java.base, java.desktop, java.xml,
            // java.prefs, java.logging, java.datatransfer, jdk.crypto.ec) y sin
            // java.sql la app revienta al abrir SQLite con
            // NoClassDefFoundError: java/sql/Driver; sin java.net.http, la sección
            // 3apps revienta al consultar GitHub con NoClassDefFoundError:
            // java/net/http/HttpClient (ulx3Apps.kt). Los dos bugs solo aparecen
            // en los formatos con JRE propio (.deb/.rpm/.AppImage/tar.gz), nunca
            // con run ni el uber-jar (usan el Java completo del sistema).
            modules("java.sql", "java.net.http")
            description = "Linux Helm - lanzador de scripts y panel de información del sistema"
            vendor = "LinuxHelm"
            linux {
                // Categoría del menú de aplicaciones (.desktop "Categories=";
                // appCategory solo afecta al "Section:" del .deb)
                menuGroup = "Utility"
                // Maintainer del .deb: jpackage compone "vendor <debMaintainer>",
                // así que aquí va solo el email (política Debian: "Nombre <email>")
                debMaintainer = "71718967+abeguerr01@users.noreply.github.com"
                // Icono PROYECTO (logo.png, 512x512) en vez del icono por
                // defecto de jpackage: se usa para el .desktop del menú y para
                // /usr/share/pixmaps/linux-helm.png (lo copia el spec RPM).
                iconFile.set(
                    rootProject.file("shared/src/commonMain/composeResources/drawable/logo.png"),
                )
            }
        }
    }
}

// ── RPM: .desktop en /usr/share/applications + symlink /usr/bin/linux-helm ──
// jpackage no instala nada en /usr (solo /opt y su .desktop interno), así que
// se inyectan dos plantillas en el --resource-dir de jpackage ANTES de que
// ejecute: el spec RPM (linux-helm.spec) y el descriptor de menú
// ("Linux Helm.desktop"). El plugin de Compose limpia el directorio de
// recursos y escribe sus propios ficheros tras configureEach/doFirst, pero
// ANTES de lanzar jpackage — por eso la copia ocurre dentro de un shim que
// sustituye al binario jpackage real (javaHome se redirige a <shimDir>, y
// jvmToolFile() ejecuta <shimDir>/bin/jpackage).
tasks.withType(AbstractJPackageTask::class.java).configureEach {
    if (name != "packageRpm") return@configureEach

    val jpackageTemplatesPath = rootProject.layout.projectDirectory
        .dir("desktopApp/jpackage").asFile.absolutePath
    val jpackageShimDir = layout.buildDirectory.dir("compose/jpackageShim")

    // Editar las plantillas invalida la caché de configuración / re-ejecuta.
    inputs.dir(jpackageTemplatesPath)

    doFirst {
        val shimDir = jpackageShimDir.get().asFile
        val realJpackage = File(javaHome.get(), "bin/jpackage")

        // Plantilla del shim: sustituye los placeholders y la hace ejecutable.
        val shim = File(shimDir, "bin/jpackage")
        shim.parentFile.mkdirs()
        shim.writeText(
            File("$jpackageTemplatesPath/jpackage-shim.sh")
                .readText()
                .replace("@REAL_JPACKAGE@", realJpackage.absolutePath)
                .replace("@TEMPLATES_DIR@", jpackageTemplatesPath),
        )
        shim.setExecutable(true)

        // javaHome.get() aquí sigue siendo el JDK real del sistema (jvmToolFile()
        // ya lo resolvió). Lo redirigimos al shim: el plugin ejecutará
        // <shimDir>/bin/jpackage en su lugar (initState() no lee javaHome,
        // solo javaRuntimePropertiesFile, así que es seguro).
        javaHome.set(shimDir.absolutePath)
    }
}

// .tar.gz portátil: comprime la app-image que genera "createDistributable"
// (launcher + jars + runtime de Java recortado, no requiere Java instalado).
//
// Además incluye un LANZADOR-INSTALADOR en bin/Linux Helm: al ejecutarlo escribe
// ~/.local/share/applications/linuxhelm.desktop (rutas absolutas, sin root) y
// después arranca la app, así que el .tar.gz aparece en el menú de aplicaciones.
// Para que ese script ocupe "bin/Linux Helm" hay que renombrar el binario real
// que genera jpackage —y su .cfg con él, porque el lanzador localiza su
// configuración con su propio nombre (sin renombrarlo falla con
// "Error opening …/LinuxHelm.cfg")—. Solo se renombra DENTRO de esta tarea:
// la app-image de build/ queda intacta para .deb/.rpm/AppImage.
val packageTarGz = tasks.register<Tar>("packageTarGz") {
    group = "compose desktop"
    description = "Crea un .tar.gz portátil de la aplicación"
    dependsOn("createDistributable")

    // IMPORTANTE: sin esto, Gradle archiva TODO con permisos 0644 y al
    // descomprimir ni el lanzador (bin/Linux Helm) ni jspawnhelper (el binario
    // que Java usa para lanzar kdialog/zenity/terminales) son ejecutables.
    // Se archivan los permisos reales del disco (+x incluido).
    useFileSystemPermissions()

    val arch = System.getProperty("os.arch").let { if (it == "amd64") "x86_64" else it }
    archiveFileName.set("linux-helm-$appVersion-linux-$arch.tar.gz")
    destinationDirectory.set(layout.buildDirectory.dir("compose/binaries/main/tar"))

    from(layout.buildDirectory.dir("compose/binaries/main/app")) {
        // Renombra el binario real y su .cfg para liberar el nombre
        // "bin/Linux Helm" (lo ocupa el script instalador).
        eachFile {
            when (path) {
                "Linux Helm/bin/Linux Helm" ->
                    relativePath = RelativePath(false, "Linux Helm", "bin", "LinuxHelm")
                "Linux Helm/lib/app/Linux Helm.cfg" ->
                    relativePath = RelativePath(false, "Linux Helm", "lib", "app", "LinuxHelm.cfg")
            }
        }
    }
    // El instalador (bin/Linux Helm) y el icono que referencia el .desktop.
    from(layout.projectDirectory.dir("targz")) {
        into("Linux Helm")
    }
    from(rootProject.file("shared/src/commonMain/composeResources/drawable/logo.png")) {
        into("Linux Helm")
    }

    compression = Compression.GZIP
}

// ---------- AppImage ----------
val appImageArch = System.getProperty("os.arch").let { if (it == "amd64") "x86_64" else it }

// Localiza appimagetool sin depender del PATH de la terminal (así funciona
// igual desde IntelliJ o CI): 1) variable APPIMAGETOOL, 2) instalación local
// en ~/.local/share/appimagetool, 3) PATH del sistema.
val appImageTool = System.getenv("APPIMAGETOOL") ?: run {
    val local = File(System.getProperty("user.home"), ".local/share/appimagetool/appimagetool")
    if (local.canExecute()) local.absolutePath else "appimagetool"
}

// Limpia el AppDir previo: los ficheros del runtime de jlink llegan de solo
// lectura y Sync no podría sobrescribirlos en builds sucesivos.
val cleanAppImageDir = tasks.register<Delete>("cleanAppImageDir") {
    group = "compose desktop"
    description = "Elimina el AppDir del AppImage"
    delete(layout.buildDirectory.dir("compose/binaries/main/appimage/AppDir"))
}

// 1) Prepara el AppDir: contenido de la app-image + AppRun + .desktop + icono
//    (AppRun y .desktop viven como plantillas en desktopApp/appimage/)
val prepareAppImageDir = tasks.register<Sync>("prepareAppImageDir") {
    group = "compose desktop"
    description = "Prepara el directorio AppDir para el AppImage"
    dependsOn(cleanAppImageDir, "createDistributable")

    from(layout.buildDirectory.dir("compose/binaries/main/app/Linux Helm"))
    from(layout.projectDirectory.dir("appimage"))
    from(rootProject.file("shared/src/commonMain/composeResources/drawable/logo.png")) {
        rename { "linuxhelm.png" }
    }
    into(layout.buildDirectory.dir("compose/binaries/main/appimage/AppDir"))
}

// 2) Empaqueta el AppDir en un .AppImage con appimagetool.
val packageAppImage = tasks.register<Exec>("packageAppImage") {
    group = "compose desktop"
    description = "Crea un .AppImage portátil de la aplicación"
    dependsOn(prepareAppImageDir)

    val appDir = layout.buildDirectory.dir("compose/binaries/main/appimage/AppDir")
    val outputFile = layout.buildDirectory.file(
        "compose/binaries/main/appimage/linux-helm-$appVersion-linux-$appImageArch.AppImage"
    )
    inputs.dir(appDir)
    outputs.file(outputFile)
    environment("ARCH", appImageArch)

    // AppRun debe ser ejecutable dentro del AppImage (el repo no guarda ese bit)
    doFirst {
        appDir.get().asFile.resolve("AppRun").setExecutable(true)
    }

    commandLine(appImageTool.split(' '))
    argumentProviders.add(CommandLineArgumentProvider {
        listOf(appDir.get().asFile.absolutePath, outputFile.get().asFile.absolutePath)
    })
}