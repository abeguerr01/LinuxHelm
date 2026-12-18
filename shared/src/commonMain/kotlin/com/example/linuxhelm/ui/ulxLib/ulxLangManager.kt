package com.example.linuxhelm.ui.ulxLib

object ulxLangManager {
    fun setSpanish(){
        ulxLang.Inicio = "Inicio"
        ulxLang.Informacion = "Información"
        ulxLang.Herramientas = "Herramientas"
        ulxLang.Configuracion = "Configuración"
        ulxLang.VerSitio = "Ver sitio"
        ulxLang.PackageManager = "Gestor de paquetes"
        ulxLang.NoPackageManagerFound = "No se encontró ningún gestor de paquetes"
        ulxLang.DetectedStorageDrives = "Unidades de almacenamiento detectadas"
        ulxLang.Montado = "Montado"
        ulxLang.NoMontado = "No montado"
        ulxLang.EnUso = "En uso"
        ulxLang.Idioma = "Idioma"
        ulxLang.Tema = "Tema"
        ulxLang.Claro = "Claro"
        ulxLang.Oscuro = "Oscuro"
        ulxLang.Escala = "Escala de interfaz"
        ulxLang.AniadirScript = "Añadir script"
        ulxLang.Aniadir = "Añadir"
        ulxLang.Nombre = "Nombre"
        ulxLang.SitioWeb = "Sitio web (opcional)"
        ulxLang.SinScripts = "Todavía no se han añadido scripts"
        ulxLang.ArchivoNoEncontrado = "Archivo no encontrado en la ruta registrada"
        ulxLang.SinPermisoEjecucion = "El archivo no tiene permiso de ejecución (+x)"
        ulxLang.Quitar = "Quitar"
        ulxLang.Ejecutar = "Ejecutar"
        ulxLang.Cerrar = "Cerrar"
        ulxLang.SinTerminal = "No se encontró ningún emulador de terminal"
        ulxLang.SinTerminalDetalle = "Instala una terminal (gnome-terminal, konsole, xterm…) para ejecutar scripts"
        ulxLang.TerminalSalioCon = "terminó con código de salida"
        ulxLang.TerminalPulsaTecla = "Pulsa una tecla para cerrar"
        ulxLang.SinTerminalOpcion = "Ejecutar sin terminal (aplicaciones gráficas)"
        ulxLang.ErrorAlEjecutar = "No se pudo iniciar el programa"
        ulxLang.ErrorAlEjecutarDetalle =
            "Puede que no sea un programa ejecutable en este sistema (arquitectura, dependencias…)."
        // Tarjeta "Equipo"
        ulxLang.Equipo = "Equipo"
        ulxLang.Cpu = "CPU"
        ulxLang.Nucleos = "núcleos"
        ulxLang.Carga = "Carga"
        ulxLang.Ram = "RAM"
        ulxLang.Temperaturas = "Temperaturas"
        ulxLang.TiempoEncendido = "Tiempo encendido"
        ulxLang.Kernel = "Kernel"
        ulxLang.Sistema = "Sistema"
        ulxLang.Escritorio = "Escritorio"
        ulxLang.Cargando = "Cargando…"
        // Dashboard (pantalla principal)
        ulxLang.Actividad = "Actividad reciente"
        ulxLang.SinDatos = "Sin datos todavía"
        // ScreenTools: búsqueda y favoritos
        ulxLang.Buscar = "Buscar"
        ulxLang.SinResultados = "Sin resultados"
        ulxLang.Favorito = "Favorito"
        // ScreenLanzadores (accesos directos del menú)
        ulxLang.Lanzadores = "Accesos directos del menú"
        ulxLang.LanzadoresCorto = "Lanzadores"
        ulxLang.Crear = "Crear"
        ulxLang.Editar = "Editar"
        ulxLang.Guardar = "Guardar"
        ulxLang.Borrar = "Borrar"
        ulxLang.Recargar = "Recargar"
        ulxLang.Comentario = "Comentario"
        ulxLang.EtiquetaExec = "Comando"
        ulxLang.EtiquetaIcono = "Icono"
        ulxLang.EtiquetaCategorias = "Categorías"
        ulxLang.OrigenUsuario = "Usuario"
        ulxLang.OrigenSistema = "Sistema"
        ulxLang.SinLanzadores = "No se han encontrado accesos directos"
        ulxLang.EdicionInvalida = "El nombre no puede estar vacío"
        ulxLang.EditadoOk = "Cambios guardados"
        ulxLang.EditadoError = "No se pudieron guardar los cambios"
        ulxLang.EditadoCancelado = "Guardado cancelado (sin permisos)"
        ulxLang.BorradoOk = "Acceso directo eliminado"
        ulxLang.BorradoError = "No se pudo eliminar el acceso directo"
        ulxLang.BorradoCancelado = "Borrado cancelado (sin permisos)"
        ulxLang.BorradoConfirmar = "Se borrará el fichero del acceso directo:"
        ulxLang.PediraContrasena = "Se pedirá la contraseña de administrador."
        ulxLang.SinHerramientaCrear = "No se encontró la herramienta de creación"
        ulxLang.SinHerramientaCrearDetalle =
            "ulxDotDesktopCreator no está instalado en esta aplicación."
        // Screen3Apps (apps de terceros)
        ulxLang.AppsTerceros = "Apps de terceros"
        ulxLang.AppsTercerosCorto = "3apps"
        ulxLang.Instalar = "Instalar"
        ulxLang.Actualizar = "Actualizar"
        ulxLang.NoInstalada = "No instalada"
        ulxLang.Instalada = "Instalada"
        ulxLang.Actualizable = "Actualizable"
        ulxLang.Descargando = "Descargando…"
        ulxLang.SinCatalogo3Apps =
            "El catálogo está vacío: añade apps en ulxCatalogo3Apps.kt"
        ulxLang.ErrorConsultaGitHub = "No se pudo obtener la última versión desde GitHub"
        ulxLang.ErrorDescarga = "La descarga falló"
        ulxLang.ErrorTipoPaquete = "Este tipo de paquete aún no está soportado"
        // Aviso de terceros, aviso legal, licencias y desinstalación
        ulxLang.AppsTercerosAviso =
            "Apps de terceros: se descargan desde GitHub y no están afiliadas ni revisadas por LinuxHelm."
        ulxLang.AvisoLegal = "Aviso legal"
        ulxLang.AvisoLegalCuerpo =
            "Estas aplicaciones son de terceros: LinuxHelm solo las descarga del repositorio " +
                "oficial indicado en el catálogo y las ejecuta en tu equipo. No las desarrolla, " +
                "no las revisa y no tiene afiliación alguna con sus autores. Cada programa se " +
                "distribuye bajo la licencia de su proyecto (indicada más abajo); respetarla es " +
                "tu responsabilidad. Se ofrecen tal cual, sin garantía de ningún tipo: LinuxHelm " +
                "no se responsabiliza de daños, pérdida de datos ni de ningún otro problema " +
                "derivado de su uso. Las marcas y los nombres pertenecen a sus propietarios."
        ulxLang.Licencias = "Licencia de cada app del catálogo:"
        ulxLang.Licencia = "Licencia"
        ulxLang.LicenciaNoInformada = "no informada"
        // Desinstalar una app
        ulxLang.Eliminar = "Eliminar"
        ulxLang.EliminarConfirmar =
            "¿Eliminar esta app del equipo? Se borra su carpeta y sus ficheros de 3apps/; " +
                "podrás volver a instalarla cuando quieras."
        ulxLang.Eliminada = "App eliminada."
        ulxLang.ErrorEliminar = "No se pudo eliminar la carpeta de la app."
    }

    fun setEnglish(){
        ulxLang.Inicio = "Home"
        ulxLang.Informacion = "Information"
        ulxLang.Herramientas = "Tools"
        ulxLang.Configuracion = "Configuration"
        ulxLang.VerSitio = "Check site"
        ulxLang.PackageManager = "Package manager"
        ulxLang.NoPackageManagerFound = "No package manager found"
        ulxLang.DetectedStorageDrives = "Detected storage drives"
        ulxLang.Montado = "Mounted"
        ulxLang.NoMontado = "Unmounted"
        ulxLang.EnUso = "Used"
        ulxLang.Idioma = "Language"
        ulxLang.Tema = "Theme"
        ulxLang.Claro = "Light"
        ulxLang.Oscuro = "Dark"
        ulxLang.Escala = "Interface scale"
        ulxLang.AniadirScript = "Add script"
        ulxLang.Aniadir = "Add"
        ulxLang.Nombre = "Name"
        ulxLang.SitioWeb = "Website (optional)"
        ulxLang.SinScripts = "No scripts added yet"
        ulxLang.ArchivoNoEncontrado = "File not found at the registered path"
        ulxLang.SinPermisoEjecucion = "The file has no execute permission (+x)"
        ulxLang.Quitar = "Remove"
        ulxLang.Ejecutar = "Run"
        ulxLang.Cerrar = "Close"
        ulxLang.SinTerminal = "No terminal emulator found"
        ulxLang.SinTerminalDetalle = "Install a terminal (gnome-terminal, konsole, xterm…) to run scripts"
        ulxLang.TerminalSalioCon = "finished with exit code"
        ulxLang.TerminalPulsaTecla = "Press any key to close"
        ulxLang.SinTerminalOpcion = "Run without terminal (GUI applications)"
        ulxLang.ErrorAlEjecutar = "Could not start the program"
        ulxLang.ErrorAlEjecutarDetalle =
            "It may not be an executable that works on this system (architecture, dependencies…)."
        // Machine card
        ulxLang.Equipo = "Machine"
        ulxLang.Cpu = "CPU"
        ulxLang.Nucleos = "cores"
        ulxLang.Carga = "Load"
        ulxLang.Ram = "RAM"
        ulxLang.Temperaturas = "Temperatures"
        ulxLang.TiempoEncendido = "Uptime"
        ulxLang.Kernel = "Kernel"
        ulxLang.Sistema = "System"
        ulxLang.Escritorio = "Desktop"
        ulxLang.Cargando = "Loading…"
        // Dashboard (pantalla principal)
        ulxLang.Actividad = "Recent activity"
        ulxLang.SinDatos = "No data yet"
        // ScreenTools: búsqueda y favoritos
        ulxLang.Buscar = "Search"
        ulxLang.SinResultados = "No matches found"
        ulxLang.Favorito = "Favorite"
        // ScreenLanzadores (menu shortcuts)
        ulxLang.Lanzadores = "Menu shortcuts"
        ulxLang.LanzadoresCorto = "Launchers"
        ulxLang.Crear = "Create"
        ulxLang.Editar = "Edit"
        ulxLang.Guardar = "Save"
        ulxLang.Borrar = "Delete"
        ulxLang.Recargar = "Reload"
        ulxLang.Comentario = "Comment"
        ulxLang.EtiquetaExec = "Command"
        ulxLang.EtiquetaIcono = "Icon"
        ulxLang.EtiquetaCategorias = "Categories"
        ulxLang.OrigenUsuario = "User"
        ulxLang.OrigenSistema = "System"
        ulxLang.SinLanzadores = "No shortcuts found"
        ulxLang.EdicionInvalida = "The name cannot be empty"
        ulxLang.EditadoOk = "Changes saved"
        ulxLang.EditadoError = "Could not save the changes"
        ulxLang.EditadoCancelado = "Save cancelled (no permission)"
        ulxLang.BorradoOk = "Shortcut deleted"
        ulxLang.BorradoError = "Could not delete the shortcut"
        ulxLang.BorradoCancelado = "Delete cancelled (no permission)"
        ulxLang.BorradoConfirmar = "The shortcut file will be deleted:"
        ulxLang.PediraContrasena = "You will be asked for the administrator password."
        ulxLang.SinHerramientaCrear = "Creation tool not found"
        ulxLang.SinHerramientaCrearDetalle =
            "ulxDotDesktopCreator is not installed in this application."
        // Screen3Apps (third-party apps)
        ulxLang.AppsTerceros = "Third-party apps"
        ulxLang.AppsTercerosCorto = "3apps"
        ulxLang.Instalar = "Install"
        ulxLang.Actualizar = "Update"
        ulxLang.NoInstalada = "Not installed"
        ulxLang.Instalada = "Installed"
        ulxLang.Actualizable = "Update available"
        ulxLang.Descargando = "Downloading…"
        ulxLang.SinCatalogo3Apps =
            "The catalog is empty: add apps in ulxCatalogo3Apps.kt"
        ulxLang.ErrorConsultaGitHub = "Could not fetch the latest version from GitHub"
        ulxLang.ErrorDescarga = "The download failed"
        ulxLang.ErrorTipoPaquete = "This package type is not supported yet"
        // Third-party notice, legal notice, licences and uninstall
        ulxLang.AppsTercerosAviso =
            "Third-party apps: downloaded from GitHub, not affiliated with or reviewed by LinuxHelm."
        ulxLang.AvisoLegal = "Legal notice"
        ulxLang.AvisoLegalCuerpo =
            "These are third-party applications: LinuxHelm only downloads them from the official " +
                "repository listed in the catalogue and runs them on your machine. It neither " +
                "develops nor reviews them and has no affiliation with their authors. Each program " +
                "is distributed under its own project's licence (listed below); complying with it " +
                "is your responsibility. They are provided as is, without warranty of any kind: " +
                "LinuxHelm is not liable for damage, data loss or any other issue arising from " +
                "their use. Trademarks and names belong to their respective owners."
        ulxLang.Licencias = "Licence of each app in the catalogue:"
        ulxLang.Licencia = "Licence"
        ulxLang.LicenciaNoInformada = "not stated"
        // Uninstall an app
        ulxLang.Eliminar = "Remove"
        ulxLang.EliminarConfirmar =
            "Remove this app from your machine? Its folder and files under 3apps/ are deleted; " +
                "you can install it again whenever you want."
        ulxLang.Eliminada = "App removed."
        ulxLang.ErrorEliminar = "Could not delete the app folder."
    }

    fun setChinese() {
        ulxLang.Inicio = "首页"
        ulxLang.Informacion = "信息"
        ulxLang.Herramientas = "工具"
        ulxLang.Configuracion = "配置"
        ulxLang.VerSitio = "查看网站"
        ulxLang.PackageManager = "包管理器"
        ulxLang.NoPackageManagerFound = "未找到包管理器"
        ulxLang.DetectedStorageDrives = "检测到的存储驱动器"
        ulxLang.Montado = "已挂载"
        ulxLang.NoMontado = "未挂载"
        ulxLang.EnUso = "已使用"
        ulxLang.Idioma = "语言"
        ulxLang.Tema = "主题"
        ulxLang.Claro = "浅色"
        ulxLang.Oscuro = "深色"
        ulxLang.Escala = "界面缩放"
        ulxLang.AniadirScript = "添加脚本"
        ulxLang.Aniadir = "添加"
        ulxLang.Nombre = "名称"
        ulxLang.SitioWeb = "网站（可选）"
        ulxLang.SinScripts = "尚未添加脚本"
        ulxLang.ArchivoNoEncontrado = "在注册路径中未找到文件"
        ulxLang.SinPermisoEjecucion = "文件没有执行权限 (+x)"
        ulxLang.Quitar = "删除"
        ulxLang.Ejecutar = "运行"
        ulxLang.Cerrar = "关闭"
        ulxLang.SinTerminal = "未找到终端模拟器"
        ulxLang.SinTerminalDetalle = "安装终端（gnome-terminal、konsole、xterm…）以运行脚本"
        ulxLang.TerminalSalioCon = "以退出代码结束"
        ulxLang.TerminalPulsaTecla = "按任意键关闭"
        ulxLang.SinTerminalOpcion = "无终端运行（图形应用）"
        ulxLang.ErrorAlEjecutar = "无法启动程序"
        ulxLang.ErrorAlEjecutarDetalle =
            "该程序可能无法在此系统上运行（架构、依赖…）。"
        // “主机”信息卡片
        ulxLang.Equipo = "主机"
        ulxLang.Cpu = "CPU"
        ulxLang.Nucleos = "核心"
        ulxLang.Carga = "负载"
        ulxLang.Ram = "RAM"
        ulxLang.Temperaturas = "温度"
        ulxLang.TiempoEncendido = "运行时间"
        ulxLang.Kernel = "内核"
        ulxLang.Sistema = "系统"
        ulxLang.Escritorio = "桌面环境"
        ulxLang.Cargando = "加载中…"
        // Dashboard（主屏幕）
        ulxLang.Actividad = "最近活动"
        ulxLang.SinDatos = "暂无数据"
        // ScreenTools：搜索与收藏
        ulxLang.Buscar = "搜索"
        ulxLang.SinResultados = "无匹配结果"
        ulxLang.Favorito = "收藏"
        // ScreenLanzadores（菜单快捷方式）
        ulxLang.Lanzadores = "菜单快捷方式"
        ulxLang.LanzadoresCorto = "启动器"
        ulxLang.Crear = "创建"
        ulxLang.Editar = "编辑"
        ulxLang.Guardar = "保存"
        ulxLang.Borrar = "删除"
        ulxLang.Recargar = "重新加载"
        ulxLang.Comentario = "注释"
        ulxLang.EtiquetaExec = "命令"
        ulxLang.EtiquetaIcono = "图标"
        ulxLang.EtiquetaCategorias = "分类"
        ulxLang.OrigenUsuario = "用户"
        ulxLang.OrigenSistema = "系统"
        ulxLang.SinLanzadores = "未找到快捷方式"
        ulxLang.EdicionInvalida = "名称不能为空"
        ulxLang.EditadoOk = "更改已保存"
        ulxLang.EditadoError = "无法保存更改"
        ulxLang.EditadoCancelado = "已取消保存（无权限）"
        ulxLang.BorradoOk = "快捷方式已删除"
        ulxLang.BorradoError = "无法删除快捷方式"
        ulxLang.BorradoCancelado = "已取消删除（无权限）"
        ulxLang.BorradoConfirmar = "将删除快捷方式文件："
        ulxLang.PediraContrasena = "将要求输入管理员密码。"
        ulxLang.SinHerramientaCrear = "未找到创建工具"
        ulxLang.SinHerramientaCrearDetalle = "ulxDotDesktopCreator 未安装在此应用中。"
        // Screen3Apps（第三方应用）
        ulxLang.AppsTerceros = "第三方应用"
        ulxLang.AppsTercerosCorto = "3apps"
        ulxLang.Instalar = "安装"
        ulxLang.Actualizar = "更新"
        ulxLang.NoInstalada = "未安装"
        ulxLang.Instalada = "已安装"
        ulxLang.Actualizable = "可更新"
        ulxLang.Descargando = "正在下载…"
        ulxLang.SinCatalogo3Apps = "目录为空：请在 ulxCatalogo3Apps.kt 中添加应用"
        ulxLang.ErrorConsultaGitHub = "无法从 GitHub 获取最新版本"
        ulxLang.ErrorDescarga = "下载失败"
        ulxLang.ErrorTipoPaquete = "尚不支持这种软件包类型"
        // 第三方提示、法律声明、许可证与卸载
        ulxLang.AppsTercerosAviso = "第三方应用：从 GitHub 下载，与 LinuxHelm 无关联，也未经其审核。"
        ulxLang.AvisoLegal = "法律声明"
        ulxLang.AvisoLegalCuerpo =
            "这些是第三方应用：LinuxHelm 仅从目录中标明的官方仓库下载并在您的电脑上运行。" +
                "它既不开发也不审核这些软件，与作者没有任何关联。每个程序均按其项目的许可证分发" +
                "（见下）；遵守许可证是您的责任。软件按“原样”提供，不作任何保证：LinuxHelm " +
                "不对因使用造成的损坏、数据丢失或其他任何问题负责。商标与名称归各自所有者所有。"
        ulxLang.Licencias = "目录中每个应用的许可证："
        ulxLang.Licencia = "许可证"
        ulxLang.LicenciaNoInformada = "未注明"
        // 卸载应用
        ulxLang.Eliminar = "删除"
        ulxLang.EliminarConfirmar =
            "要从电脑中删除此应用吗？将删除它在 3apps/ 下的文件夹和文件；以后可随时重新安装。"
        ulxLang.Eliminada = "应用已删除。"
        ulxLang.ErrorEliminar = "无法删除该应用的文件夹。"
    }

    fun setPortuguese() {
        ulxLang.Inicio = "Início"
        ulxLang.Informacion = "Informações"
        ulxLang.Herramientas = "Ferramentas"
        ulxLang.Configuracion = "Configuração"
        ulxLang.VerSitio = "Verificar site"
        ulxLang.PackageManager = "Gerenciador de pacotes"
        ulxLang.NoPackageManagerFound = "Nenhum gerenciador de pacotes encontrado"
        ulxLang.DetectedStorageDrives = "Unidades de armazenamento detectadas"
        ulxLang.Montado = "Montado"
        ulxLang.NoMontado = "Desmontado"
        ulxLang.EnUso = "Usado"
        ulxLang.Idioma = "Idioma"
        ulxLang.Tema = "Tema"
        ulxLang.Claro = "Claro"
        ulxLang.Oscuro = "Escuro"
        ulxLang.Escala = "Escala da interface"
        ulxLang.AniadirScript = "Adicionar script"
        ulxLang.Aniadir = "Adicionar"
        ulxLang.Nombre = "Nome"
        ulxLang.SitioWeb = "Site (opcional)"
        ulxLang.SinScripts = "Nenhum script adicionado ainda"
        ulxLang.ArchivoNoEncontrado = "Arquivo não encontrado no caminho registrado"
        ulxLang.SinPermisoEjecucion = "O arquivo não tem permissão de execução (+x)"
        ulxLang.Quitar = "Remover"
        ulxLang.Ejecutar = "Executar"
        ulxLang.Cerrar = "Fechar"
        ulxLang.SinTerminal = "Nenhum emulador de terminal encontrado"
        ulxLang.SinTerminalDetalle = "Instale um terminal (gnome-terminal, konsole, xterm…) para executar scripts"
        ulxLang.TerminalSalioCon = "terminou com código de saída"
        ulxLang.TerminalPulsaTecla = "Pressione qualquer tecla para fechar"
        ulxLang.SinTerminalOpcion = "Executar sem terminal (aplicativos gráficos)"
        ulxLang.ErrorAlEjecutar = "Não foi possível iniciar o programa"
        ulxLang.ErrorAlEjecutarDetalle =
            "Pode não ser um executável compatível com este sistema (arquitetura, dependências…)."
        // Card "Computador"
        ulxLang.Equipo = "Computador"
        ulxLang.Cpu = "CPU"
        ulxLang.Nucleos = "núcleos"
        ulxLang.Carga = "Carga"
        ulxLang.Ram = "RAM"
        ulxLang.Temperaturas = "Temperaturas"
        ulxLang.TiempoEncendido = "Tempo ligado"
        ulxLang.Kernel = "Kernel"
        ulxLang.Sistema = "Sistema"
        ulxLang.Escritorio = "Área de trabalho"
        ulxLang.Cargando = "Carregando…"
        // Dashboard (tela inicial)
        ulxLang.Actividad = "Atividade recente"
        ulxLang.SinDatos = "Sem dados ainda"
        // ScreenTools: busca e favoritos
        ulxLang.Buscar = "Buscar"
        ulxLang.SinResultados = "Nenhum resultado"
        ulxLang.Favorito = "Favorito"
        // ScreenLanzadores (atalhos do menu)
        ulxLang.Lanzadores = "Atalhas do menu"
        ulxLang.LanzadoresCorto = "Lançadores"
        ulxLang.Crear = "Criar"
        ulxLang.Editar = "Editar"
        ulxLang.Guardar = "Salvar"
        ulxLang.Borrar = "Excluir"
        ulxLang.Recargar = "Recarregar"
        ulxLang.Comentario = "Comentário"
        ulxLang.EtiquetaExec = "Comando"
        ulxLang.EtiquetaIcono = "Ícone"
        ulxLang.EtiquetaCategorias = "Categorias"
        ulxLang.OrigenUsuario = "Usuário"
        ulxLang.OrigenSistema = "Sistema"
        ulxLang.SinLanzadores = "Nenhum atalho encontrado"
        ulxLang.EdicionInvalida = "O nome não pode ficar vazio"
        ulxLang.EditadoOk = "Alterações salvas"
        ulxLang.EditadoError = "Não foi possível salvar as alterações"
        ulxLang.EditadoCancelado = "Salvamento cancelado (sem permissão)"
        ulxLang.BorradoOk = "Atalho excluído"
        ulxLang.BorradoError = "Não foi possível excluir o atalho"
        ulxLang.BorradoCancelado = "Exclusão cancelada (sem permissão)"
        ulxLang.BorradoConfirmar = "O ficheiro do atalha será excluído:"
        ulxLang.PediraContrasena = "Será solicitada a senha de administrador."
        ulxLang.SinHerramientaCrear = "Ferramenta de criação não encontrada"
        ulxLang.SinHerramientaCrearDetalle =
            "ulxDotDesktopCreator não está instalado nesta aplicação."
        // Screen3Apps (apps de terceiros)
        ulxLang.AppsTerceros = "Apps de terceiros"
        ulxLang.AppsTercerosCorto = "3apps"
        ulxLang.Instalar = "Instalar"
        ulxLang.Actualizar = "Atualizar"
        ulxLang.NoInstalada = "Não instalada"
        ulxLang.Instalada = "Instalada"
        ulxLang.Actualizable = "Atualizável"
        ulxLang.Descargando = "Baixando…"
        ulxLang.SinCatalogo3Apps =
            "O catálogo está vazio: adicione apps em ulxCatalogo3Apps.kt"
        ulxLang.ErrorConsultaGitHub = "Não foi possível obter a última versão do GitHub"
        ulxLang.ErrorDescarga = "O download falhou"
        ulxLang.ErrorTipoPaquete = "Este tipo de pacote ainda não é suportado"
        // Aviso de terceiros, aviso legal, licenças e desinstalação
        ulxLang.AppsTercerosAviso =
            "Apps de terceiros: descarregadas do GitHub, não são afiliadas nem revistas pelo LinuxHelm."
        ulxLang.AvisoLegal = "Aviso legal"
        ulxLang.AvisoLegalCuerpo =
            "Estas são aplicações de terceiros: o LinuxHelm apenas as descarrega do repositório " +
                "oficial indicado no catálogo e as executa no seu computador. Não as desenvolve, " +
                "não as revista e não tem qualquer afiliação com os autores. Cada programa é " +
                "distribuído sob a licença do seu projeto (indicada abaixo); cumprir a licença é " +
                "da sua responsabilidade. São fornecidas como estão, sem qualquer garantia: o " +
                "LinuxHelm não se responsabiliza por danos, perda de dados ou qualquer outro " +
                "problema decorrente do seu uso. As marcas e os nomes pertencem aos respectivos " +
                "proprietários."
        ulxLang.Licencias = "Licença de cada app do catálogo:"
        ulxLang.Licencia = "Licença"
        ulxLang.LicenciaNoInformada = "não indicada"
        // Desinstalar uma app
        ulxLang.Eliminar = "Eliminar"
        ulxLang.EliminarConfirmar =
            "Remover esta app do seu computador? A pasta e os ficheiros em 3apps/ são apagados; " +
                "pode reinstalá-la quando quiser."
        ulxLang.Eliminada = "App removida."
        ulxLang.ErrorEliminar = "Não foi possível apagar a pasta da app."
    }

    /**
     * Aplica el idioma guardado en la BD.
     *
     * Se guarda el literal propio del selector de idioma ("English", "Español",
     * "中文 (zhōngwén)", "Português" — ver ScreenConfiguracion): son valores
     * fijos del código que nunca se traducen, así que sirven de clave estable
     * entre sesiones. Cualquier otro valor (o null) deja el inglés por defecto.
     */
    fun applySaved(lang: String?) {
        when (lang) {
            "Español" -> setSpanish()
            "中文 (zhōngwén)" -> setChinese()
            "Português" -> setPortuguese()
            else -> setEnglish()
        }
    }
}