# AppRincon_Grupo1 — Flujo por acceso, Tienda Departamental Rincón Sur

MVP para la asignatura **DSY1105 Desarrollo de Aplicaciones Móviles** (CITT Plaza Norte).
Resuelve el caso *"Segmentación del flujo de clientes por acceso en tienda de retail"* registrando,
en cada uno de los **4 accesos**, las **entradas y salidas**, el **género**, el **rango etario**,
los **niños acompañantes** y si la persona **compró o no**.

Los accesos se distribuyen así: **1, 2 y 3 en el primer piso; 4 en el segundo piso**.

## Cómo funciona en la tienda

La tienda ya cuenta con **pórticos** (torniquetes de conteo) en cada acceso, que entregan el
número de personas que transitan. Esos pórticos **no distinguen entrada de salida, género, edad ni
acompañantes**, por lo que la app cumple dos roles complementarios:

1. **Captura rápida (operador de cámaras)**: una persona frente a las cámaras de seguridad observa
   a los clientes y registra, con botones e iconos, cuántas personas entran o salen por acceso,
   su género, la característica etaria y si vienen con niños. En las salidas, apenas se elige la
   característica etaria, un segundo popup pregunta si la persona compró. Dos toques por persona,
   sin formularios largos.
2. **Conteos de pórticos**: al cierre de cada bloque horario se digita, por acceso, el total de
   personas que marcó el pórtico (un solo número, porque el pórtico no separa entradas de salidas).

El **Dashboard** cruza ambas fuentes **por acceso**: compara el total del pórtico con la suma de
entradas y salidas registradas por el operador, y muestra la diferencia y el **porcentaje de
cobertura** (qué proporción del flujo real quedó caracterizada). También calcula aforo neto (que
nunca se muestra negativo: si las salidas superan a las entradas se informa 0), conversión de compra
(sobre las salidas con dato), distribución por género/edad y niños acompañantes.

> **Privacidad**: el operador solo registra **conteos agregados** (cuántos hombres, mujeres, otros,
> niños). La app no guarda nombres, RUT, rostros ni imágenes de las personas.

**No hay datos ficticios ni siembra automática**: la base local arranca vacía y solo contiene lo que el
operador digita. El flujo se guarda en **Room/SQLite** en el teléfono; las **reglas de negocio** viven
en un backend Spring Boot opcional (ver [`docs/BACKEND_REGLAS.md`](docs/BACKEND_REGLAS.md)).

## Stack

| Capa | Tecnología |
|---|---|
| Frontend | Kotlin, Android Studio, Jetpack Compose, Material 3, MVVM |
| Persistencia | **Room / SQLite** para el flujo (+ DataStore Preferences para el modo de análisis) |
| Reglas de negocio | **Backend Spring Boot 3 + JPA + SQLite** consumido con **Retrofit** |
| Sesión | **Login contra el backend** con token Bearer y roles ADMIN / OPERADOR |
| Pruebas | JUnit 4 (validaciones, resúmenes, cruce con pórticos, reglas de solo lectura, CRUD de registros en la capa Retrofit, sincronización y módulos por rol) |

> El backend (`backend/`) es **opcional**: si no está encendido, la app sigue capturando el flujo
> con normalidad y aplica las reglas locales de respaldo. Ver la sección *Cómo ejecutar*.

## Modelo de datos

### `registros_flujo`

| Campo | Descripción |
|---|---|
| `accesoId` | 1–4 (el catálogo define el piso de cada acceso) |
| `fechaHora` | Momento del registro |
| `movimiento` | `ENTRADA` o `SALIDA` |
| `genero` | `FEMENINO`, `MASCULINO`, `OTRO`, `NO_DECLARA` |
| `rangoEtario` | Característica etaria: `Joven`, `Adulto`, `Adulto mayor` (los rangos antiguos se agrupan en estas tres y nunca se muestran) |
| `cantidad` | Personas del grupo con ese movimiento/género/rango |
| `ninosAcompanantes` | Niños adicionales que acompañan al grupo (0–20) |
| `compro` | Solo en salidas: `true`/`false`; en entradas queda `null` (la compra se conoce al salir) |

Un solo guardado genera **una fila por combinación género/característica/compra** con cantidad mayor
que cero; los niños acompañantes se descuentan una sola vez (en la primera fila) para no duplicar el conteo.

### `conteos_portico`

| Campo | Descripción |
|---|---|
| `accesoId` | 1–4 |
| `fechaMillis` | Inicio del día (una lectura por acceso y día) |
| `personas` | Total de personas que marcó el pórtico (tránsitos, sin separar entrada/salida) |
| `actualizadoEn` | Última edición del registro |

Índice único `(accesoId, fechaMillis)`: volver a guardar el día **actualiza** la lectura en lugar
de duplicarla.

### Migraciones

La base `rincon_flujo.db` está en la **versión 4**:

- **v1 → v2**: transforma el esquema anterior (`tipo`) en `movimiento` + `compro`.
- **v2 → v3**: crea `conteos_portico` con su índice único.
- **v3 → v4**: los pórticos pasan de `entradas`/`salidas` a un único total `personas`
  (`entradas + salidas` de las lecturas existentes).

Las migraciones están registradas en `AppDatabase`, por lo que una instalación existente conserva
sus registros al actualizar la app.

## Flujo funcional

0. **Login**: al abrir la app se pide usuario y contraseña contra el backend Spring Boot
   (`POST /api/auth/login`). El servidor devuelve un token con el rol; la app lo guarda y lo
   envía como `Authorization: Bearer` en cada llamada. Sin token válido no se entra a la
   navegación. Usuarios sembrados: `admin` / `admin123` (ADMIN) y `operador` / `operador123`
   (OPERADOR). El cierre de sesión está en el menú lateral y en Perfil.
1. **Dashboard**: entradas, salidas, aforo neto y % de conversión general; tarjetas por acceso con
   su piso, filtro por periodo (Hoy / 7 días / Todo) y estado vacío cuando aún no hay registros.
   Incluye el panel **Cruce con pórticos** (pórtico vs. registrado, diferencia y cobertura) y, con el
   *Modo análisis* activo o en pantallas expandidas, el perfil de las entradas (género,
   característica etaria y niños acompañantes) junto a la compra declarada en las salidas.
2. **Registro rápido**: se elige acceso (chips 1–4 con su piso) y movimiento (Entrada / Salida).
   Luego se toca la tarjeta del género (**Femenino** o **Masculino**) y se abre un **popup animado**
   donde se elige la característica: **Joven**, **Adulto** o **Adulto mayor**. Si el movimiento es
   **Salida**, se encadena un **segundo popup animado** con la pregunta **¿Compró?**
   (**Sí, compró** / **No compró** / **Sin dato**); en las entradas ese popup no aparece nunca.
   El detalle del conteo queda debajo con −/+ para corregir, junto al botón **+1** de la tarjeta de
   niños acompañantes. Un botón **Guardar N** confirma cuántas personas se registraron y limpia los
   contadores manteniendo el acceso y el movimiento para seguir capturando.
3. **Pórticos**: por cada acceso se digita el total de personas del día que marcó el pórtico y se
   guarda con un solo botón; dejar un acceso en blanco elimina su lectura del día.
4. **Modo análisis**: pantalla con el estado persistente (DataStore), animaciones y un botón
   **Ver gráficos del flujo** que abre, con una transición de diapositiva + fundido, la pantalla de
   gráficos. Ahí se dibujan con Compose (sin librerías externas) las barras de entradas/salidas por
   acceso, las donas de género y de característica etaria, la dona de compra en las salidas
   (compró / no compró / sin dato), los acompañantes niños y las barras de cobertura de pórticos,
   todo filtrable por periodo. La misma información se resume en el dashboard cuando el modo está
   activo.
5. **Perfil**: foto del operador desde galería o cámara, tarjeta con la sesión activa
   (usuario y rol) y botón **Cerrar sesión**.
6. **Registros de flujo (CRUD completo)**: pantalla con la lista de entradas y salidas capturadas,
   filtros por periodo y acceso, totales del filtro y las acciones **Crear**, **Leer**, **Editar** y
   **Eliminar** sobre cada registro (`registros_flujo`). El diálogo permite corregir acceso,
   movimiento, género, característica etaria, cantidad (1–500), niños acompañantes y, solo en las
   salidas, si la persona compró. Cada cambio se guarda en Room y se copia al backend
   (`POST` / `PUT` / `DELETE api/flujo`).
7. **Sincronización**: cada guardado de flujo o de pórticos se copia al backend en segundo plano
   (Room sigue siendo la fuente de verdad). La tarjeta **Sincronizar todo** del dashboard reenvía
   lo acumulado; el servidor deduplica, así que repetirla no duplica filas.

> **Las reglas de negocio no tienen pantalla propia**: las define el negocio y las siembra el
> backend Spring Boot. La app solo las **consulta** (`GET api/reglas`) para validar los topes de
> personas y niños, los accesos habilitados y la obligatoriedad de informar la compra en las
> salidas. Nadie las crea, edita ni elimina desde la aplicación —ni siquiera el rol ADMIN—; si el
> negocio cambia una regla, se actualiza en el servidor y la app la aplica en la siguiente consulta.

## Módulos por rol

El menú se arma según el rol de la sesión y la navegación está **guardada por rol**: las rutas de
análisis existen para restaurar el estado, pero el OPERADOR no las ve en el menú y, si llega a
ellas, la app lo devuelve al Dashboard.

| Módulo | ADMIN | OPERADOR |
|---|:---:|:---:|
| Dashboard · *Flujo por acceso* | ✅ | ✅ |
| Registro rápido | ✅ | ✅ |
| Registros de flujo (CRUD completo) | ✅ | ✅ |
| Conteos de pórticos | ✅ | ✅ |
| Modo análisis | ✅ | — |
| Gráficos del flujo | ✅ | — |
| Perfil (sesión y servidor) | ✅ | ✅ |

- El menú lateral muestra el encabezado del rol (*ADMIN · módulo de gestión* / *OPERADOR · módulo de
  captura*) y el título de la sección (*Módulos de administración* / *Módulos de operación*).
- La barra inferior es la misma para ambos roles (Dashboard, Registro, Registros, Pórticos, Perfil).
- Perfil lista los **módulos habilitados** del rol y la tarjeta de sesión permite cambiar de usuario.
- Si la pantalla guardada en el *back stack* pertenece a un módulo que el nuevo rol no tiene, la app
  vuelve sola al Dashboard (`Screen.disponible`).
- El CRUD de registros queda disponible para los dos roles; lo que cambia es el acceso a los
  módulos de análisis.

## Qué se tomó de cada guía

| Guía | Contenido aplicado | Dónde está |
|---|---|---|
| 7 — Proyecto MVVM + colaboración | Carpetas `ui/`, `viewmodel/`, `model/`, `data/` (repository), convención `AppNombre_GrupoX`, plan GitHub/Trello | estructura del proyecto, esta sección |
| 8 — Pantalla base | Scaffold, TopAppBar, Column/Row, Text, Button, Image, Modifier, colores de MaterialTheme | `DashboardScreen.kt`, `AppNavigation.kt`, `res/drawable/logo_rincon.xml` |
| 9 — Adaptabilidad | Window Size Classes (Compact / Medium / Expanded) con `obtenerWindowSizeClass()` | `ui/utils/WindowSizeUtils.kt`, `DashboardScreen.kt` |
| 10 — Navegación | `sealed class Screen`, `NavigationEvent`, `MainViewModel`, NavHost, Drawer, NavigationBar | paquete `navigation/`, `MainViewModel.kt` |
| 11 — Formularios | `RegistroUiState` / `RegistroErrores`, validación reactiva, ViewModel con API de incremento/decremento | `model/RegistroUiState.kt`, `model/RegistroErrores.kt`, `RegistroViewModel.kt`, `RegistroScreen.kt` |
| 12 — Animaciones y estados | DataStore, `rememberSaveable`, `derivedStateOf`, `animateColorAsState`, `AnimatedVisibility`, `AnimatedContent`, transiciones del NavHost, loader | `ModoViewModel.kt`, `ModoScreen.kt`, `AnalisisScreen.kt`, `ModoDataStore.kt` |
| 13 — Recurso nativo | Galería (`GetContent`) y cámara (`TakePicture`), `FileProvider`, `ImagenInteligente` circular | `PerfilViewModel.kt`, `PerfilScreen.kt`, `ui/components/ImagenInteligente.kt`, `res/xml/file_paths.xml` |

## Estructura del código

```
app/src/main/java/com/rinconsur/conteo/
├── data/local/          Room: AppDatabase, RegistroDao, ConteoPorticoDao
├── data/preferences/    ModoDataStore (DataStore de preferencias)
├── data/repository/     FlujoRepository (única puerta de entrada a los datos)
├── data/remoto/         Retrofit: ApiRincon, ClienteRemoto, ReglasRemotoRepositorio,
│                        FlujoRemotoRepositorio, DTOs
├── model/               RegistroFlujo, ConteoPortico, Resumen, CrucePorticos, RegistroUiState,
│                        RegistroErrores, GrupoConteo, Catalogos, Periodo, Reglas
├── viewmodel/           Dashboard, Registro, Registros (CRUD), ConteoPorticos, Modo, Perfil, Main
├── ui/screens/          Dashboard, Registro (+ RegistroPopups e IconosRegistro), Registros (CRUD),
│                        Porticos, Modo, Analisis, Perfil
├── ui/components/       TarjetaAcceso, PanelCrucePorticos, Graficos (barras/donas), ImagenInteligente
├── ui/utils/            WindowSizeUtils, Porcentajes
└── navigation/          Screen, NavigationEvent, AppNavigation

app/src/main/res/values/strings.xml → todos los textos visibles de la UI
```

## Cómo ejecutar

**App**: abrir la carpeta raíz en Android Studio (Ladybug o superior), esperar la sincronización
de Gradle y ejecutar en un emulador API 33+. La captura de flujo funciona sin backend; si el
servidor está encendido, lo capturado se copia solo.
Para la cámara (Guía 13) usa un teléfono real.

```bash
./gradlew :app:testDebugUnitTest    # pruebas unitarias (Windows: gradlew.bat)
./gradlew :app:assembleDebug        # APK de depuración
```

**Backend de reglas (opcional)**: requiere JDK 17+ y Maven.

```powershell
cd backend
mvn spring-boot:run      # queda escuchando en http://localhost:8080
```

Al arrancar se siembran los usuarios `admin` / `admin123` (ADMIN) y `operador` / `operador123`
(OPERADOR). El login de la app usa esas credenciales y las reglas quedan protegidas por token.

Desde el emulador la app lo alcanza en `http://10.0.2.2:8080/`. En un teléfono físico la
dirección se escribe **dentro de la app** (menú lateral → **Perfil** → *Servidor del backend*):
basta la IPv4 del PC (`ipconfig`) y el botón **Guardar y probar**. No hay que recompilar ni
tocar `res/xml/network_security_config.xml`, que ya permite HTTP plano en la red local.
Detalle paso a paso en `docs/BACKEND_REGLAS.md`, sección 10.

```powershell
cd backend
mvn test                 # 14 pruebas del servidor
```

**APK firmada**: crear `keystore.properties` en la raíz (ver `docs/BACKEND_REGLAS.md`, sección 8)
y luego:

```powershell
./gradlew :app:assembleRelease
```

Salida: `app/build/outputs/apk/release/app-release.apk`.

El wrapper de Gradle ya está incluido en el repositorio.

## Plan de trabajo en pareja (GitHub + Trello)

Tablero Trello con listas **Por hacer / En curso / Finalizado**. Commits y ramas sugeridos, tomados de las guías:

| Rama | Mensaje de commit |
|---|---|
| `main` | Inicio de proyecto + estructura base MVVM |
| `feature/home-screen` | Pantalla HomeScreen con estructura Scaffold |
| `feature/navegacion` | Navegación y menú generado |
| `feature/registro-formulario` | Captura rápida con botones e iconos |
| `feature/porticos` | Conteos de pórticos y cruce de información |
| `feature/estado-animaciones` | Estado y animaciones |
| `feature/imagen-inteligente` | Funcionalidad cámara y galería integrada |

Checklist de la tarjeta de cámara (Guía 13): ViewModel, ImagenInteligente, Galería, Cámara, Test en físico, GitHub, Evidencia.
Evidencias a adjuntar: capturas del Dashboard (compact y expanded) con el cruce de pórticos, registro rápido con datos reales, pantalla de pórticos, imagen desde galería y desde cámara.

## Notas

- Cambié `lifecycle-viewmodel-compose` de `2.8.0-rc02` (de las guías) a la versión estable `2.8.6`.
- La galería usa el selector del sistema (`GetContent`), por eso no pide permisos de almacenamiento; la cámara sí pide `CAMERA` en tiempo de ejecución.
- Se agregó `material-icons-extended` para los iconos de género, niños y movimientos usados en la captura rápida.
- Los conteos de pórticos se ingresan **manualmente** por ahora; si la tienda expone una API o
  exportación CSV de los pórticos, el siguiente paso es cargarlos en `conteos_portico` sin cambiar
  el resto de la app.
- El backend se ejecuta con **SQLite** (`backend/datos/conteo.db`, ignorado por Git) para no exigir
  un motor adicional. La firma de la APK usa `keystore.properties` + `rincon-release.jks`, ambos
  ignorados por Git.
- `allowBackup` sigue en `false` a propósito: los conteos son datos operativos del local y no deben
  salir del dispositivo por respaldo en la nube.
