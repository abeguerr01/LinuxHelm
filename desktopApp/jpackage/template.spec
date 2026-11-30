Summary: APPLICATION_SUMMARY
Name: APPLICATION_PACKAGE
Version: APPLICATION_VERSION
Release: APPLICATION_RELEASE
License: APPLICATION_LICENSE_TYPE
Vendor: APPLICATION_VENDOR

%if "xAPPLICATION_URL" != "x"
URL: APPLICATION_URL
%endif

%if "xAPPLICATION_PREFIX" != "x"
Prefix: APPLICATION_PREFIX
%endif

Provides: APPLICATION_PACKAGE

%if "xAPPLICATION_GROUP" != "x"
Group: APPLICATION_GROUP
%endif

# update-desktop-database (invocado en %post y %postun) lo proporciona
# desktop-file-utils; sin él el caché del menú no se refresca.
Requires: desktop-file-utils

Autoprov: 0
Autoreq: 0
%if "xPACKAGE_DEFAULT_DEPENDENCIES" != "x" || "xPACKAGE_CUSTOM_DEPENDENCIES" != "x"
Requires: PACKAGE_DEFAULT_DEPENDENCIES PACKAGE_CUSTOM_DEPENDENCIES
%endif

#comment line below to enable effective jar compression
#it could easily get your package size from 40 to 15Mb but
#build time will substantially increase and it may require unpack200/system java to install
%define __jar_repack %{nil}

# on RHEL we got unwanted improved debugging enhancements
%define _build_id_links none

%define package_filelist %{_builddir}/%{name}.files
%define app_filelist %{_builddir}/%{name}.app.files
%define filesystem_filelist %{_builddir}/%{name}.filesystem.files

%define default_filesystem / /opt /usr /usr/bin /usr/lib /usr/local /usr/local/bin /usr/local/lib

%description
APPLICATION_DESCRIPTION

%global __os_install_post %{nil}

%prep

%build

%install
rm -rf %{buildroot}
install -d -m 755 %{buildroot}APPLICATION_DIRECTORY
cp -r %{_sourcedir}APPLICATION_DIRECTORY/* %{buildroot}APPLICATION_DIRECTORY
if [ "$(echo %{_sourcedir}/lib/systemd/system/*.service)" != '%{_sourcedir}/lib/systemd/system/*.service' ]; then
  install -d -m 755 %{buildroot}/lib/systemd/system
  cp %{_sourcedir}/lib/systemd/system/*.service %{buildroot}/lib/systemd/system
fi
%if "xAPPLICATION_LICENSE_FILE" != "x"
  %define license_install_file %{_defaultlicensedir}/%{name}-%{version}/%{basename:APPLICATION_LICENSE_FILE}
  install -d -m 755 "%{buildroot}%{dirname:%{license_install_file}}"
  install -m 644 "APPLICATION_LICENSE_FILE" "%{buildroot}%{license_install_file}"
%endif

# ---------------------------------------------------------------------------
# Integración con el menú de aplicaciones (GNOME/KDE).
#
# jpackage lo deja todo dentro de /opt/linux-helm: el lanzador se llama
# "bin/Linux Helm" (con espacio) y su .desktop vive en lib/, fuera de los
# directorios XDG que escanean los escritorios, así que la app no aparece
# en el menú. Aquí se:
#   1. renombra el lanzador y su .cfg a "linux-helm" (el lanzador
#      localiza su configuración con su propio nombre),
#   2. copia el .desktop a /usr/share/applications/linux-helm.desktop,
#   3. copia el icono a /usr/share/pixmaps/linux-helm.png,
#   4. crea el symlink /usr/bin/linux-helm -> /opt/linux-helm/bin/linux-helm,
#   5. elimina el .desktop que queda dentro de /opt (ya instalado en /usr).
#
# Todo ocurre ANTES de generar el filelist de más abajo, para que estos
# ficheros entren en %files automáticamente.
# ---------------------------------------------------------------------------
APPDIR=%{buildroot}APPLICATION_DIRECTORY

# 1) Lanzador y su .cfg sin espacios en el nombre.
if [ -f "$APPDIR/bin/Linux Helm" ]; then
  mv "$APPDIR/bin/Linux Helm" "$APPDIR/bin/linux-helm" || exit 1
fi
if [ -f "$APPDIR/lib/app/Linux Helm.cfg" ]; then
  mv "$APPDIR/lib/app/Linux Helm.cfg" "$APPDIR/lib/app/linux-helm.cfg" || exit 1
fi

install -d -m 755 %{buildroot}/usr/share/applications || exit 1
install -d -m 755 %{buildroot}/usr/share/pixmaps || exit 1
install -d -m 755 %{buildroot}/usr/bin || exit 1

# 2) Fichero .desktop del menú (lo genera jpackage dentro de lib/).
DESKTOP_SRC=$(find "$APPDIR" -maxdepth 2 -type f -name '*.desktop' -print -quit)
if [ -z "$DESKTOP_SRC" ]; then
  echo "ERROR: jpackage no generó ningún .desktop en $APPDIR" >&2
  exit 1
fi
install -m 644 "$DESKTOP_SRC" %{buildroot}/usr/share/applications/linux-helm.desktop || exit 1
rm -f "$DESKTOP_SRC"

# 3) Icono del menú.
if [ ! -f "$APPDIR/lib/Linux_Helm.png" ]; then
  echo "ERROR: jpackage no generó el icono $APPDIR/lib/Linux_Helm.png" >&2
  exit 1
fi
install -m 644 "$APPDIR/lib/Linux_Helm.png" %{buildroot}/usr/share/pixmaps/linux-helm.png || exit 1

# 4) Lanzador en el PATH.
ln -sf APPLICATION_DIRECTORY/bin/linux-helm %{buildroot}/usr/bin/linux-helm || exit 1

(cd %{buildroot} && find . -path ./lib/systemd -prune -o -type d -print) | sed -e 's/^\.//' -e '/^$/d' | sort > %{app_filelist}
{ rpm -ql filesystem || echo %{default_filesystem}; } | sort > %{filesystem_filelist}
comm -23 %{app_filelist} %{filesystem_filelist} > %{package_filelist}
sed -i -e 's/.*/%dir "&"/' %{package_filelist}
(cd %{buildroot} && find . -not -type d) | sed -e 's/^\.//' -e 's/.*/"&"/' >> %{package_filelist}
%if "xAPPLICATION_LICENSE_FILE" != "x"
  sed -i -e 's|"%{license_install_file}"||' -e '/^$/d' %{package_filelist}
%endif

%files -f %{package_filelist}
%if "xAPPLICATION_LICENSE_FILE" != "x"
  %license "%{license_install_file}"
%endif

%post
package_type=rpm
LAUNCHER_AS_SERVICE_SCRIPTS
# El .desktop ya va dentro del paquete; solo hay que refrescar su caché.
update-desktop-database /usr/share/applications >/dev/null 2>&1 || true
LAUNCHER_AS_SERVICE_COMMANDS_INSTALL

%pre
package_type=rpm
LAUNCHER_AS_SERVICE_SCRIPTS
if [ "$1" = 2 ]; then
  true; LAUNCHER_AS_SERVICE_COMMANDS_UNINSTALL
fi

%preun
package_type=rpm
LAUNCHER_AS_SERVICE_SCRIPTS
LAUNCHER_AS_SERVICE_COMMANDS_UNINSTALL

%postun
# Al desinstalar (y al actualizar) hay que invalidar la caché del menú.
update-desktop-database /usr/share/applications >/dev/null 2>&1 || true

%clean
