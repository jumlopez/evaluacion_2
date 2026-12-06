# Reglas de negocio: backend Spring Boot + Retrofit

Documento de apoyo para entender cómo se conecta la app Android con el backend que
publica las **reglas de negocio** del sistema de conteo.

> **Las reglas son un catálogo fijo**: las define el negocio y las siembra el
> servidor. La app solo las **consulta** (`GET`); el CRUD completo (crear, leer,
> editar, eliminar) vive en los **registros de entrada y salida** (`/api/flujo`).
> Nadie crea, edita ni elimina reglas desde la aplicación, ni siquiera con rol ADMIN.

---

## 1. ¿Qué problema resuelve?

Las reglas del negocio (tope de personas por registro, accesos habilitados, catálogo
de características etarias, etc.) estaban escritas dentro del código de la app. Eso
obliga a publicar una nueva versión de la APK cada vez que la tienda cambia un
parámetro.

Ahora esas reglas viven en un servidor y la app las consume por HTTP:

```
┌──────────────────────┐        HTTP/JSON        ┌──────────────────────────┐
│  App Android         │  ───────────────────►   │  Backend Spring Boot     │
│  (Retrofit + Gson)   │  ◄───────────────────   │  (JPA + SQLite)          │
└──────────────────────┘                         └──────────────────────────┘
        Room/SQLite                                     datos/conteo.db
     (registros de flujo)                            (reglas de negocio)
```

- **Room/SQLite en el teléfono**: sigue guardando los registros de flujo y los
  conteos de pórticos. Funciona sin internet.
- **SQLite en el servidor**: guarda solo las reglas de negocio, que son de **solo
  lectura** para la app. Cambiar una regla es una decisión del negocio: se ajusta en
  el servidor (siembra o base de datos) y la app la aplica en la siguiente consulta,
  sin recompilar la APK.

---

## 2. Estructura del backend

```
backend/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/rinconsur/conteo/api/
    │   │   ├── ConteoApiApplication.java     arranque (crea ./datos)
    │   │   ├── dominio/                      entidades JPA
    │   │   │   ├── ReglaNegocio.java
    │   │   │   ├── RegistroFlujo.java
    │   │   │   ├── ConteoPortico.java
    │   │   │   ├── Usuario.java              usuario y rol (ADMIN / OPERADOR)
    │   │   │   ├── Sesion.java               token con expiración
    │   │   │   ├── RolUsuario.java
    │   │   │   └── TipoRegla.java
    │   │   ├── seguridad/HashClave.java      PBKDF2 para las contraseñas
    │   │   ├── config/                       AuthInterceptor + WebConfig
    │   │   ├── repositorio/                  interfaces Spring Data JPA
    │   │   ├── dto/                          lo que viaja por JSON
    │   │   ├── exception/                    excepciones propias y manejador global
    │   │   │   ├── ResourceNotFoundException.java   404
    │   │   │   ├── ConflictException.java           409
    │   │   │   ├── BusinessRuleException.java       400
    │   │   │   ├── NoAutorizadoException.java       401
    │   │   │   └── GlobalExceptionHandler.java      JSON uniforme de error
    │   │   ├── servicio/                     lógica y validaciones
    │   │   └── web/                          controladores REST
    │   └── resources/application.properties
    └── test/
        ├── java/com/rinconsur/conteo/api/
        │   ├── AuthControllerTest.java           7 pruebas (login y roles)
        │   ├── FlujoServicioTest.java            4 pruebas
        │   └── ReglaNegocioControllerTest.java   3 pruebas
        └── resources/application.properties      SQLite en memoria
```

Capas: **web → servicio → repositorio → dominio**, con **exception** como salida
transversal. El controlador nunca toca la base de datos; el servicio es el único que
valida y el único que lanza las excepciones de negocio.

---

## 3. Cómo levantar el backend

Requisitos: **JDK 17 o superior** y **Maven 3.9+**.

```powershell
cd backend
mvn spring-boot:run
```

Debe aparecer `Tomcat started on port 8080`. Se crea el archivo `backend/datos/conteo.db`
y, en el primer arranque, `ReglaNegocioServicio.sembrar()` inserta las seis reglas
por defecto. `AuthServicio.sembrar()` crea dos usuarios:

| Usuario | Contraseña | Rol | Permisos |
|---------|------------|-----|----------|
| `admin` | `admin123` | ADMIN | Leer reglas y métricas; CRUD de registros de flujo; módulos de análisis |
| `operador` | `operador123` | OPERADOR | Leer reglas; CRUD de registros de flujo |

Ninguno de los dos roles modifica las reglas: son un catálogo fijo del negocio.

### Módulos de la app por rol

El backend solo distingue el rol en el `SesionDto`; **la separación de vistas ocurre en la
app**, que arma el menú y registra las rutas del `NavHost` según `sesion.esAdmin`:

| Módulo (`Screen`) | ADMIN | OPERADOR |
|---|:---:|:---:|
| Dashboard · *Flujo por acceso* | ✅ | ✅ |
| Registro rápido | ✅ | ✅ |
| Registros de flujo (CRUD completo) | ✅ | ✅ |
| Conteos de pórticos | ✅ | ✅ |
| Modo análisis (`Screen.Modo`, `soloAdmin`) | ✅ | — |
| Gráficos del flujo (`Screen.Analisis`, `soloAdmin`) | ✅ | — |
| Perfil (sesión y servidor) | ✅ | ✅ |

`Screen.menuLateral(esAdmin)` y `Screen.barraInferior(esAdmin)` filtran con
`Screen.disponible()`. `AppNavigation` deja las rutas declaradas (para restaurar el *back stack*),
pero el OPERADOR no las ve en el menú y un `LaunchedEffect` lo devuelve al Dashboard si el *back
stack* guardado apunta a un módulo que su rol no tiene. El dashboard también oculta el panel de
segmentación y el atajo a gráficos cuando el rol no es ADMIN.

Las credenciales y la duración de la sesión (12 h) se cambian en
`backend/src/main/resources/application.properties`
(`app.auth.admin.usuario`, `app.auth.admin.clave`, `app.auth.operador.*`,
`app.auth.sesion.horas`). Las contraseñas se guardan con **PBKDF2WithHmacSHA256**
(120 000 iteraciones y sal aleatoria), nunca en texto plano.

Comprobar que responde:

```powershell
curl http://localhost:8080/api/estado
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d '{\"usuario\":\"admin\",\"clave\":\"admin123\"}'
```

El login devuelve `{token, usuario, nombre, rol, expiraEn}`. Ese token se envía como
`Authorization: Bearer <token>` en el resto de las llamadas:

```powershell
curl http://localhost:8080/api/reglas -H "Authorization: Bearer <token>"
```

Ejecutar las pruebas del servidor (14 en total):

```powershell
cd backend
mvn test
```

---

## 4. Endpoints

### Sesión (login)

| Método | Ruta | Qué hace | Respuesta |
|--------|------|----------|-----------|
| POST | `/api/auth/login` | Valida usuario y contraseña | 200 + `SesionDto` / 401 |
| GET | `/api/auth/sesion` | Valida el token actual | 200 + `SesionDto` / 401 |
| POST | `/api/auth/logout` | Invalida el token | 204 / 401 |
| GET | `/api/estado` | Comprobación pública del backend | 200 + `{estado, hora}` |

`AuthInterceptor` protege todo `/api/**` salvo `/api/auth/login` y `/api/estado`:
sin cabecera o con un token vencido responde **401**. No hay reglas de escritura por
rol: el catálogo de reglas es de solo lectura para ADMIN y OPERADOR.
La app guarda el token en SharedPreferences y lo adjunta en cada petición con un
interceptor de OkHttp.

### Reglas de negocio (catálogo de solo lectura)

> Requieren un token válido; las usan ambos roles para validar la captura y nadie
> las modifica desde la app. **La app no tiene pantalla de reglas**: solo las lee.

| Método | Ruta | Qué hace | Respuesta |
|--------|------|----------|-----------|
| GET | `/api/reglas` | Lista todas | 200 + `ReglaNegocioDto[]` |
| GET | `/api/reglas/{id}` | Una por id | 200 / 404 |
| GET | `/api/reglas/clave/{clave}` | Una por clave | 200 / 404 |
| POST / PUT / DELETE | `/api/reglas…` | No existe: la app no las modifica | **405** |

Cuerpo de una regla:

```json
{
  "clave": "MAX_PERSONAS_POR_REGISTRO",
  "valor": "500",
  "tipo": "ENTERO",
  "descripcion": "Tope de personas adultas por registro",
  "activa": true
}
```

### Flujo y pórticos (aquí vive el CRUD completo)

| Método | Ruta | Qué hace |
|--------|------|----------|
| GET | `/api/flujo?acceso=1&desde=0` | Registros capturados (leer) |
| GET | `/api/flujo/{id}` | Un registro por id (leer) |
| POST | `/api/flujo` | Crea un registro validando las reglas |
| PUT | `/api/flujo/{id}` | Edita un registro (misma validación que el alta) |
| DELETE | `/api/flujo/{id}` | Elimina un registro |
| GET | `/api/flujo/resumen` | Totales por acceso (aforo nunca negativo) |
| GET | `/api/flujo/cruce` | Cruce pórtico vs. registrado |
| GET | `/api/porticos?acceso=1&dia=...` | Conteos de pórtico |
| POST | `/api/porticos` | Guarda el conteo de un acceso/día |

El **CRUD completo de entradas y salidas** está en `/api/flujo`: crear (`POST`),
leer (`GET`), modificar (`PUT`) y eliminar (`DELETE`). La app expone las cuatro
acciones en la pantalla **Registros**, sobre la tabla local `registros_flujo`; el
servidor recibe la copia best-effort de cada cambio.

`POST /api/flujo` y `POST /api/porticos` son **idempotentes**, que es lo que permite
repetir la sincronización sin miedo:

- Un registro de flujo se identifica por una huella calculada con su contenido
  (`acceso | fechaHora | movimiento | género | característica | cantidad | niños | compró`).
  Si la huella ya existe, el servidor devuelve el registro guardado con el **mismo
  `id`** en vez de crear otra fila (`FlujoServicio.crear`).
- Un conteo de pórtico se identifica por `accesoId + fechaMillis`, así que reenviarlo
  actualiza `personas` en el registro existente (`PorticoServicio.crear`).

### Errores

`GlobalExceptionHandler` (`@RestControllerAdvice`) traduce cualquier excepción a un
cuerpo uniforme, así Retrofit nunca recibe una página de error HTML:

```json
{
  "timestamp": "2026-11-28T16:52:03.444",
  "status": 400,
  "message": "clave: la clave es obligatoria",
  "errors": { "clave": "la clave es obligatoria" }
}
```

| Excepción | HTTP | Cuándo |
|-----------|------|--------|
| `ResourceNotFoundException` | **404** | id o clave que no existe |
| `ConflictException` | **409** | clave duplicada al crear o renombrar |
| `BusinessRuleException` | **400** | regla de negocio violada (acceso no habilitado, tope excedido…) |
| `NoAutorizadoException` | **401** | login con credenciales incorrectas |
| `DataIntegrityViolationException` | **409** | la base rechaza el borrado o la escritura |
| `MethodArgumentNotValidException` | **400** | `@Valid` falló; trae el mapa `errors` por campo |

`errors` solo aparece en los fallos de validación. La app lee `message` en
`ClienteRemoto.leerMensaje()` y lo muestra tal cual, por eso el `message` de
validación incluye el primer campo con problema.

---

## 5. Las seis reglas sembradas

| Clave | Valor por defecto | Tipo | Efecto |
|-------|-------------------|------|--------|
| `MAX_PERSONAS_POR_REGISTRO` | `500` | ENTERO | Tope de adultos por registro |
| `MAX_NINOS_ACOMPANANTES` | `20` | ENTERO | Tope de niños acompañantes |
| `ACCESOS_HABILITADOS` | `1,2,3,4` | TEXTO | Accesos operativos (3 en piso 1, 1 en piso 2) |
| `CARACTERISTICAS_ETARIAS` | `Joven,Adulto,Adulto mayor` | TEXTO | Opciones que ve el operador |
| `GENEROS_CAPTURABLES` | `FEMENINO,MASCULINO` | TEXTO | Géneros contables |
| `COMPRA_OBLIGATORIA_EN_SALIDA` | `true` | BOOLEANO | Exige informar la compra al salir |

`FlujoServicio.validarContraReglas()` aplica estas reglas en cada `POST /api/flujo`:
acceso habilitado, cantidad dentro del tope, género y característica etaria del
catálogo, `compro` obligatorio en `SALIDA` y prohibido en `ENTRADA`.

### Cambiar una regla

Las reglas **no se editan desde la app**: son un catálogo fijo del negocio. Si la
tienda cambia un parámetro, se ajusta la siembra en `ReglaNegocioServicio.sembrar()`
(o el valor en `datos/conteo.db`) y se reinicia el backend. La app lo aplica en la
siguiente consulta, sin recompilar la APK y sin botones de edición en pantalla.

---

## 6. Cómo se conecta la app (Retrofit)

| Archivo | Responsabilidad |
|---------|-----------------|
| `data/remoto/ApiRincon.kt` | Interfaz con las anotaciones `@GET`, `@POST`, `@PUT`, `@DELETE` |
| `data/remoto/ModeloRemoto.kt` | DTOs (`ReglaRemota`, `RegistroRemoto`, …) y `aModelo()` |
| `data/remoto/ClienteRemoto.kt` | Crea el `Retrofit` y traduce excepciones a `ResultadoRemoto` |
| `data/remoto/ReglasRemotoRepositorio.kt` | Consulta el catálogo de reglas (solo `GET`) |
| `data/remoto/FlujoRemotoRepositorio.kt` | Sube, edita y elimina registros de flujo; sube pórticos |
| `viewmodel/RegistrosViewModel.kt` | Estado y acciones del CRUD de registros |
| `viewmodel/SincronizacionViewModel.kt` | Estado del botón "Sincronizar todo" |
| `ui/Registros.kt` | `RegistrosScreen`: lista, diálogo de alta/edición y borrado |
| `ui/Sincronizacion.kt` | `TarjetaSincronizacion` que se muestra en el dashboard |
| `model/Reglas.kt` | `ReglaNegocio`, `ClavesRegla`, `ReglasPorDefecto` |

La app **no tiene pantalla de reglas**: el catálogo se lee del backend solo para validar
la captura y para la prueba de conexión de *Perfil*.

Flujo de una lectura:

```
RegistroViewModel (validación)  /  ServidorViewModel (Guardar y probar)
   └─ ReglasRemotoRepositorio.listar()   ·   obtenerPorClave(clave)
        └─ ApiRincon.listarReglas()          (Retrofit, suspend)
             └─ ResultadoRemoto.Ok(lista)   o   ResultadoRemoto.Error(...)
```

Ninguna llamada lanza excepciones hacia la UI: todo llega como
`ResultadoRemoto.Ok` o `ResultadoRemoto.Error(mensaje, codigo)`.

### Dirección del servidor

La URL base se puede cambiar **en caliente** desde la app, sin recompilar: menú
lateral → **Perfil** → tarjeta *Servidor del backend* → escribir la IP → **Guardar
y probar**. La app guarda la URL en `SharedPreferences` (`ServidorPreferido`),
reconstruye el cliente Retrofit y hace un `GET /api/reglas` real; si responde,
muestra `Conectado. El servidor devolvió 6 reglas.`

| Escenario | URL base | Origen |
|-----------|----------|--------|
| Emulador de Android Studio | `http://10.0.2.2:8080/` | `ClienteRemoto.URL_EMULADOR` |
| Teléfono físico en la misma red | `http://192.168.x.x:8080/` | `ClienteRemoto.URL_TELEFONO` (valor de arranque) |
| Mismo equipo con `adb reverse` | `http://localhost:8080/` | se escribe en Perfil |

`ClienteRemoto.urlPorDefecto()` decide el valor de arranque: `10.0.2.2` si la app
corre en un emulador y `URL_TELEFONO` si corre en un teléfono. `normalizarBase()`
acepta lo que la gente escribe de verdad (`192.168.1.104`, `http://pc:8080`,
con o sin barra final) y devuelve `null` si el texto no es una dirección.

Android bloquea HTTP plano desde API 28, así que `res/xml/network_security_config.xml`
usa `<base-config cleartextTrafficPermitted="true" />`. Se permite cleartext para
cualquier destino porque la IP del PC cambia con la red Wi-Fi; si el backend pasara
a Internet habría que servir HTTPS y quitar esa excepción.

### Funcionamiento sin servidor

Si el backend está apagado, la validación usa `ReglasPorDefecto` como respaldo local
y la captura sigue funcionando igual, porque el flujo se guarda en Room, no en el
servidor. La tarjeta *Servidor del backend* de *Perfil* avisa que no hubo conexión.

### Sincronización del flujo capturado

Room sigue siendo la fuente de verdad: **primero se guarda en el teléfono y después
se copia al servidor**. Si el envío falla, la captura no se pierde.

```
RegistroScreen
   └─ RegistroViewModel.guardar()
        ├─ FlujoRepository.guardarTodos()          (Room, siempre)
        └─ RinconApp.alcanceApp → FlujoRemotoRepositorio.enviarRegistros()
                                    └─ ApiRincon.crearRegistro()   (Retrofit, best-effort)

RegistrosScreen (CRUD)
   └─ RegistrosViewModel.guardar() / eliminar()
        ├─ FlujoRepository.actualizarRegistro() / eliminarRegistro()   (Room, siempre)
        └─ FlujoRemotoRepositorio.actualizarRegistro() / eliminarRegistro()
             ├─ ApiRincon.listarFlujo()          busca el id del servidor por contenido
             └─ ApiRincon.actualizarRegistro() / crearRegistro() / eliminarRegistro()
```

| Cuándo se envía | Qué se envía |
|-----------------|--------------|
| Al pulsar **Guardar** en Registro rápido | Los registros de ese guardado |
| Al pulsar **Guardar** en el diálogo de Registros | El alta (`POST`) o la edición (`PUT`) |
| Al confirmar **Eliminar** en Registros | El borrado (`DELETE`) |
| Al pulsar **Guardar conteos de hoy** en Pórticos | Las lecturas de ese día |
| Al pulsar **Sincronizar todo** en el dashboard | Todo lo que hay guardado en Room |

Detalles de implementación:

- `RinconApp.alcanceApp` es un `CoroutineScope(SupervisorJob() + Dispatchers.IO)` que
  vive lo que vive el proceso: el envío no se cancela al cambiar de pantalla.
- `FlujoRemotoRepositorio` manda un `POST` por elemento. Si el servidor rechaza uno
  (por ejemplo porque cambió una regla) sigue con los demás; si el fallo es de
  conexión corta de inmediato para no esperar el timeout una vez por registro.
- `SincronizacionViewModel` compara enviados contra totales y muestra
  `Flujo: N de M registros · Pórticos: X de Y conteos`.
- Al borrar un conteo de pórtico en el teléfono **no** se borra en el servidor: la API
  de pórticos no tiene `DELETE`. Se deja así a propósito porque el servidor es un
  histórico de solo-agregar.

---

## 7. Las pruebas unitarias de la app

Las tres primeras clases son las que cubren la integración con el servidor; el resto
(`CrucePorticosTest`, `PorcentajesTest`, `ResumenTest`, `ValidacionesTest`) ya
existían para la lógica local. En total la suite tiene **69 pruebas**.

### `NavegacionRolTest` — 5 pruebas (módulos por rol)

No usa Compose ni Android: solo las listas de `Screen`.

1. El ADMIN ve los seis módulos del menú, incluido *Modo análisis*.
2. El OPERADOR ve los cinco compartidos y no ve *Modo* ni *Gráficos*.
3. Los módulos compartidos están disponibles para ambos roles.
4. La barra inferior es igual para los dos y nunca incluye módulos `soloAdmin`.
5. Solo *Modo* y *Gráficos* están marcados como exclusivos del ADMIN.

### `AuthRemotoTest` — 4 pruebas (login)

Con una `ApiAuthFalsa`, sin backend encendido:

1. El login devuelve el token con su rol y recorta el usuario.
2. Credenciales incorrectas conservan el mensaje del servidor y el código 401.
3. `cerrarSesion()` llama al logout del backend.
4. Una sesión expirada no sirve y `esAdmin` compara el rol sin mayúsculas.

### `ReglasNegocioTest` — 5 pruebas (modelo)

No usa red ni base de datos. Verifica:

1. `comoEntero()` convierte `"500"` y devuelve `null` con texto no numérico.
2. `comoBooleano()` acepta `true` en cualquier combinación de mayúsculas.
3. `comoLista()` limpia espacios y descarta elementos vacíos.
4. `ReglasPorDefecto` cubre las seis claves con los valores esperados.
5. El `tipo` declarado de cada regla coincide con su valor.

### `ReglasRemotoTest` — 5 pruebas (capa Retrofit, solo lectura)

Usa una implementación falsa de `ApiRincon` (`ApiFalsa`), así que **no necesita el
backend encendido**:

1. Una respuesta correcta se traduce al modelo (`ReglaRemota` → `ReglaNegocio`).
2. `obtenerPorClave()` resuelve la regla con una sola llamada `GET`.
3. Un error 400 conserva el `mensaje` del servidor y el `codigo` HTTP.
4. Un fallo de red (`IOException`) llega como `Error` sin mensaje del servidor.
5. `ClienteRemoto.leerMensaje()` ignora cuerpos vacíos o que no son JSON.

### `FlujoRemotoTest` — 10 pruebas (CRUD del flujo capturado)

También con una `ApiFlujoFalsa`, sin backend encendido:

1. Los registros se mapean a `RegistroRemoto` **sin** el id local (el servidor asigna el suyo).
2. El conteo de pórtico viaja con `accesoId`, `fechaMillis` y `personas`.
3. Un registro rechazado por el servidor no impide que se envíen los siguientes.
4. Si falla la conexión, se corta después del primer intento (no espera un timeout por registro).
5. Una lista vacía no hace ninguna llamada.
6. Editar busca el original en el servidor y lo actualiza con **su** id (`PUT`), sin crear otro.
7. Si el original nunca llegó al servidor, la edición se envía como alta (`POST`).
8. Eliminar borra en el servidor el registro que coincide con el local (`DELETE`).
9. Eliminar algo que no estaba en el servidor no llama al borrado.
10. Editar sin conexión devuelve `Error` sin mensaje del servidor.

### `ServidorUrlTest` — 6 pruebas (dirección del servidor)

Cubre `ClienteRemoto.normalizarBase()` y `urlPorDefecto()`, que es lo que el
operador usa en Perfil cuando el APK ya está en el teléfono:

1. Solo la IP (`192.168.1.10`) → `http://192.168.1.10:8080/`.
2. Se respeta el puerto escrito (`http://192.168.1.10:9090` → `…:9090/`).
3. Los espacios alrededor y la barra final no se duplican.
4. Un `https://` sin puerto no recibe `:8080`.
5. Texto vacío o con espacios dentro → `null`.
6. `urlPorDefecto(emulador = true)` da `10.0.2.2` y `false` da la IP del teléfono.

Ejecutar:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Reporte HTML: `app/build/reports/tests/testDebugUnitTest/index.html`

---

## 8. Compilar y firmar la APK

### 8.1 Por qué firmar

Android solo instala APKs firmadas. La firma garantiza que la actualización venga
del mismo autor: si se publica una versión con otra clave, el sistema rechaza la
instalación. El `debug` se firma solo con una clave de desarrollo; para entregar hay
que usar una clave propia.

### 8.2 Crear el keystore (una sola vez)

```powershell
keytool -genkeypair -v `
  -keystore rincon-release.jks `
  -alias rincon `
  -keyalg RSA -keysize 2048 -validity 10000
```

`-validity 10000` son unos 27 años (Google exige que la clave siga vigente en 2033).
**Guardar el archivo y las contraseñas**: sin ellos no se puede publicar una
actualización del mismo paquete.

### 8.3 Credenciales fuera de Git

`keystore.properties` en la raíz del proyecto:

```properties
storeFile=rincon-release.jks
storePassword=TU_CONTRASEÑA
keyAlias=rincon
keyPassword=TU_CONTRASEÑA
```

`app/build.gradle.kts` lee ese archivo. Si no existe —por ejemplo en un clon nuevo—
el release se compila sin firmar y el build no falla:

```kotlin
val archivoFirma = rootProject.file("keystore.properties")
val hayFirma = archivoFirma.exists()
...
signingConfigs {
    if (hayFirma) { create("release") { /* storeFile, passwords, alias */ } }
}
```

`.gitignore` incluye `keystore.properties`, `*.jks` y `*.keystore`: **el keystore y
las contraseñas nunca se suben al repositorio**.

### 8.4 Compilar

```powershell
.\gradlew.bat :app:assembleRelease
```

Salida: `app/build/outputs/apk/release/app-release.apk`

Verificar la firma:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\34.0.0\apksigner.bat" verify --print-certs `
  app\build\outputs\apk\release\app-release.apk
```

Debe mostrar el certificado con `CN=...` y `Signer #1 certificate DN`.

---

## 9. Checklist de la demo

1. `cd backend; mvn spring-boot:run` → esperar `Tomcat started on port 8080`.
2. Abrir la app en el emulador → **iniciar sesión** con `admin` / `admin123`. El menú
   lateral muestra *Módulos de administración* con Dashboard, Registro rápido, Registros,
   Pórticos, **Modo análisis** y Perfil; Perfil lista esos mismos módulos.
3. En PowerShell, intentar modificar una regla responde **405** (la ruta no existe):
   las reglas se leen del servidor, pero nadie las escribe desde la app:

   ```powershell
   curl -X POST http://localhost:8080/api/reglas -H "Content-Type: application/json" -d "{}"
   ```

4. Cerrar sesión y entrar con `operador` / `operador123` → el menú cambia a
   *Módulos de operación*: desaparecen **Modo análisis** y **Gráficos**, y tampoco hay
   acciones de escritura sobre las reglas.
5. Menú lateral → **Registros**: aparecen las entradas y salidas capturadas con sus
   filtros de periodo y acceso.
6. **Crear**: pulsar *Nuevo registro*, elegir acceso, movimiento, género,
   característica y cantidad → *Guardar* → la fila aparece en la lista.
7. **Editar**: en esa fila pulsar *Editar*, cambiar la cantidad → *Guardar* → la
   lista y el resumen del filtro muestran el valor nuevo.
8. **Eliminar**: pulsar *Eliminar*, confirmar → la fila desaparece y el resumen baja.
9. Apagar el backend → *Perfil* → **Guardar y probar** avisa que no hubo conexión,
   pero el CRUD de **Registros** y **Registro rápido** siguen funcionando porque
   viven en Room.
10. Encender el backend → *Guardar y probar* vuelve a responder
    `Conectado. El servidor devolvió 6 reglas.`
11. En **Registro rápido**, guardar una captura de entrada (2 personas, 1 niño).
12. En la consola de PowerShell:

   ```powershell
   curl http://localhost:8080/api/flujo -H "Authorization: Bearer <token>"
   ```

   El registro debe aparecer **sin haber pulsado nada más**: la app lo subió sola.
13. Pulsar **Sincronizar todo** en el dashboard → el mensaje debe decir
   `Flujo: N de N registros · Pórticos: X de Y conteos`.
14. Volver a pulsar **Sincronizar todo** → el conteo del servidor **no cambia**
    (`curl http://localhost:8080/api/flujo/resumen` da el mismo total). Esa es la
    prueba de que la sincronización es idempotente.
15. `curl http://localhost:8080/api/flujo/cruce` → comparar `porticoPersonas` con
    `registrado` y ver la `cobertura` entre 0 y 1.

---

## 10. Probar desde un teléfono físico

Esta es la prueba que importa cuando el profesor evalúa **el APK instalado en el
teléfono**, no el emulador. Son cuatro cosas: IP, firewall, misma red y la URL en
la app.

### 10.1 Averiguar la IP del PC

```powershell
ipconfig | Select-String "IPv4"
```

Anotar la IPv4 de la interfaz que comparte con el teléfono (normalmente la de
`Wi-Fi`, por ejemplo `192.168.1.104`). Esa IP **cambia** cada vez que el PC se
conecta a otra red; por eso la app deja reescribirla sin recompilar.

### 10.2 Abrir el puerto 8080 en el firewall

Spring Boot ya escucha en todas las interfaces (`server.port=8080`, sin
`server.address`, así que el bind es `0.0.0.0`/`::`). Lo que suele faltar es el
permiso de Windows. En PowerShell **como administrador**:

```powershell
New-NetFirewallRule -DisplayName "Rincon API 8080" `
  -Direction Inbound -Protocol TCP -LocalPort 8080 -Action Allow `
  -Profile Private,Domain
```

Comprobación rápida desde el propio PC, usando la IP de red y no `localhost`:

```powershell
curl http://192.168.1.104:8080/api/reglas
```

Si esto responde pero el teléfono no, el problema es el firewall o la red, no la app.

Además, la red Wi-Fi debe estar en perfil **Privada**. Si está en Pública, Windows
bloquea casi todo:

```powershell
Get-NetConnectionProfile | Select-Object Name,NetworkCategory
```

### 10.3 Misma red y sin aislamiento de clientes

El teléfono y el PC tienen que estar en la **misma** red Wi-Fi. En redes de
universidad o de hotel suele haber *client isolation*: los equipos se ven a
Internet pero no entre sí. Síntoma típico: `curl` funciona en el PC y la app en el
teléfono dice *No se pudo conectar*.

Salida rápida para la demo: usar el **hotspot del teléfono**. El PC se conecta al
hotspot, se vuelve a mirar la IP con `ipconfig` y esa IP se escribe en Perfil.

### 10.4 Instalar el APK y apuntar la app al PC

```powershell
adb install -r app\build\outputs\apk\release\app-release.apk
```

Luego, en el teléfono:

1. Abrir la app → menú lateral → **Perfil**.
2. En *Servidor del backend*, escribir la IP del paso 10.1 (basta `192.168.1.104`:
   la app agrega `http://` y `:8080`).
3. Pulsar **Guardar y probar**. Debe aparecer
   `Conectado. El servidor devolvió 6 reglas.`
4. En **Registro rápido**, guardar una captura y después, en el PC:

   ```powershell
   curl http://localhost:8080/api/flujo
   ```

   El registro del teléfono tiene que aparecer ahí.

El botón **Usar 10.0.2.2 (emulador)** devuelve la app al valor del emulador cuando
se vuelve a Android Studio.

### 10.5 Si sigue sin conectar

| Síntoma | Causa probable | Solución |
|---------|----------------|----------|
| `No se pudo conectar…` | IP equivocada o red distinta | repetir 10.1 y 10.3 |
| `No se pudo conectar…` con `curl` OK en el PC | firewall | paso 10.2 |
| Funciona en el emulador y no en el teléfono | URL `10.0.2.2` guardada | escribir la IP real en Perfil |
| El servidor no arranca: *Port 8080 was already in use* | otro `java` con el puerto tomado | `Get-NetTCPConnection -LocalPort 8080 -State Listen` y cerrar ese proceso |

La app guarda igual en Room cuando el servidor no responde, así que una caída de
red durante la demo no pierde datos: al final se pulsa **Sincronizar todo**.