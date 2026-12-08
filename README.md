# proyectoFinal_Equipo1 - Hogarea

Gestor de tareas del hogar - Aplicaciones Móviles, ITSON.

Mock up en Figma: https://www.figma.com/design/wPXTFT53iTf7HG2pj1DfbD

## Integrantes, caso de uso individual y rama

| Integrante     | Caso de uso individual | Rama |
|----------------|---|---|
| Freddy         | Configurar el hogar | freddy/configurar-hogar |
| Rubén | Crear y editar tareas | ruben/crear-editar-tarea |
| Ángel | Detalle de tarea: completar, pausar y eliminar | angel/detalle-tarea |
| André | Estadísticas | andre/estadisticas |

## Partes colaborativas

- Mis tareas (lista semanal): Rubén y Ángel
- Crear o unirse a un hogar: Ángel y André
- Acceso (login, huella, recuperar contraseña y registro): Rubén y André
- Perfil y modo oscuro: Rubén y André
- Extras (notificaciones, puntos e historial): Ángel y André
- Base del proyecto: Freddy

## Avances y ramas

| Avance | Rama | Qué entrega |
|---|---|---|
| 1 | `frontend` | Pantallas en Jetpack Compose |
| 2 | `room` | Almacenamiento local con Room |
| 3 | `firebase` | Firebase Auth y Firestore, API REST, MVVM, huella real y el APK |

## Arquitectura (rama `firebase`)

```
UI (Compose) ◀─estado─ ViewModel (StateFlow<UiState>) ◀── Repositorios (interfaces)
                                                          ├─ Room: caché local (Flow)
                                                          ├─ Firestore: lecturas en tiempo real → Room
                                                          └─ API REST (Retrofit): escrituras con reglas
API REST (Ktor, Render) ── Firebase Admin ──▶ Firestore
Firebase Auth da la sesión; la app manda el ID token en «Authorization: Bearer».
```

- **Firebase Auth** (correo y contraseña): registro, inicio de sesión, recuperar contraseña y cerrar sesión.
- **Firestore** es la fuente de verdad de todo lo del usuario y sus hogares. Las reglas están en `firestore.rules`: cada quien lee y escribe su perfil, los miembros leen los datos de sus hogares y los datos compartidos solo los escribe la API.
- **Room** (versión 3) es solo caché: los listeners de Firestore guardan en Room y los ViewModels observan Room. Al cerrar sesión se borra. Sin internet se ve lo guardado y las acciones avisan que hace falta conexión.
- **API REST** (`api/`): valida permisos y reglas, y escribe en Firestore dentro de transacciones.
- **Lógica compartida** (`api/compartido/`): un módulo de Kotlin puro que usan la app y la API. Ahí viven los modelos de dominio, los turnos, la ventana para completar, la tabla de permisos y el catálogo de tareas predeterminadas, con sus tests. «Hoy» se calcula siempre con la zona `America/Hermosillo`.

Paquetes de la app (`mx.itson.hogarea`):

| Paquete | Contenido |
|---|---|
| `dominio.repositorio` | Interfaces de repositorio y `Resultado` |
| `datos.local.entidad`, `datos.local.dao`, `datos.local.mapeo` | Entidades de Room, DAOs y mapeadores entidad ↔ dominio |
| `datos.remoto.firestore.dto`, `datos.remoto.firestore.mapeo` | Documentos de Firestore y mapeadores documento → entidad |
| `datos.remoto.api.dto`, `datos.remoto.api.mapeo` | Peticiones y respuestas de la API, y traducción de errores |
| `datos.remoto.auth`, `datos.sincronizacion`, `datos.repositorio` | Firebase Auth, sincronización Firestore → Room e implementaciones |
| `datos.huella` | Vinculación de la huella en el teléfono (Android Keystore) |
| `ui.<pantalla>` | Pantalla (estado + lambdas), ViewModel, UiState y navegación |

Las pantallas y los ViewModels solo ven modelos de dominio: nunca entidades ni DTOs. La inyección es manual, con `Contenedor` en `HogareaApp` y una fábrica por ViewModel.

## Roles y permisos

El **permiso** (Administrador o Miembro) y el **parentesco** (Mamá, Papá, Hijo o hija, Roomie, Otro) son datos separados. El permiso se ve como la insignia «Administrador».

| Acción | Administrador | Miembro (el hogar permite editar) | Miembro (solo ver) |
|---|---|---|---|
| Ver tareas, historial, estadísticas y puntos | Sí | Sí | Sí |
| Completar un turno que le toca | Sí | Sí | Sí |
| Completar el turno de otra persona | Sí | No | No |
| Desmarcar un turno | Solo quien lo completó | Solo quien lo completó | Solo quien lo completó |
| Crear y editar tareas, agregar predeterminadas | Sí | Sí | No |
| Pausar, reanudar y eliminar tareas, quitar predeterminadas | Sí | No | No |
| Configurar el hogar, habitaciones y código de invitación | Sí | No | No |
| Dar o quitar «Administrador», quitar miembros | Sí | No | No |
| Cambiar parentesco | El de cualquiera | Solo el suyo | Solo el suyo |
| Agregar recompensas | Sí | No | No |
| Canjear recompensas con sus puntos | Sí | Sí | Sí |

Un hogar nunca se queda sin administrador: el último no puede salir ni quitarse el permiso hasta dárselo a otro miembro. La interfaz oculta o deshabilita lo que no se puede (y explica por qué) y la API responde 403 o 409.

## Huella digital

La entrada con huella usa `BiometricPrompt` y queda ligada a la cuenta que la encendió en ese teléfono: al encenderla en Perfil, la app cifra las credenciales de esa cuenta con una llave del Android Keystore que solo se puede usar con la huella. «Entrar con huella» no pide correo y solo entra a esa cuenta. Si otra cuenta la enciende en el mismo teléfono, reemplaza a la anterior con confirmación. Apagarla borra la vinculación; cerrar sesión la conserva. La vinculación es del dispositivo y no se guarda en la nube.

## API REST

Ktor + kotlinx.serialization + Firebase Admin, en `api/` (build de Gradle independiente). Todas las rutas, menos `/salud`, piden el ID token de Firebase.

| Método y ruta | Qué hace |
|---|---|
| `GET /salud` | Estado del servicio |
| `PUT /yo` | Actualiza mi perfil |
| `POST /hogares` | Crea un hogar |
| `PATCH /hogares/{h}` · `POST /hogares/{h}/codigo` | Configura el hogar · genera otro código |
| `GET /invitaciones/{codigo}` · `POST /invitaciones/{codigo}/miembros` | Vista previa del hogar · unirse |
| `PATCH` y `DELETE /hogares/{h}/miembros/{uid}` | Cambia permiso o parentesco · quita a un miembro o salir |
| `POST`, `PUT`, `DELETE /hogares/{h}/habitaciones[/{id}]` | Habitaciones |
| `POST`, `DELETE /hogares/{h}/predeterminadas[/{id}]` | Tareas predeterminadas del hogar |
| `POST`, `PUT`, `DELETE /hogares/{h}/tareas[/{t}]` | Tareas |
| `PUT`, `DELETE /hogares/{h}/tareas/{t}/pausa` | Pausar · reanudar |
| `PUT`, `DELETE /hogares/{h}/tareas/{t}/turnos/{fecha}/completada` | Completar · desmarcar un turno |
| `POST /hogares/{h}/recompensas` · `POST /hogares/{h}/recompensas/{r}/canjes` | Agregar recompensa · canjear |

Errores: 400 datos inválidos, 401 sin sesión, 403 sin permiso, 404 no existe, 409 regla del negocio (ventana cerrada, último administrador, puntos insuficientes…), 410 código vencido.

**URL pública:** la que asigna Render al desplegar la carpeta `api/` de la rama `firebase` (plan gratis: se duerme tras 15 minutos sin uso y tarda cerca de un minuto en despertar).

### Correr la API en tu computadora

1. Guarda tu llave de servicio de Firebase en `C:\Users\<usuario>\.hogarea\llave-servicio.json`. La llave nunca se sube al repositorio.
2. En una terminal:
   ```
   cd api
   ./gradlew run
   ```
   Debe salir `Hogarea API en http://0.0.0.0:8080` y `http://localhost:8080/salud` responde `{"estado":"ok"}`.
3. Datos de demostración (crea o restablece las cuentas y los dos hogares de ejemplo):
   ```
   ./gradlew run --args="sembrar"
   ```
4. Tests de la API: `./gradlew test`.

## Cuentas de demostración

| Correo | Contraseña | Casa Nainari | Depa Obregón |
|---|---|---|---|
| angel@correo.com | hogarea123 | Administrador | Miembro |
| ruben@correo.com | hogarea123 | Miembro | Administrador |
| freddy@correo.com | hogarea123 | Miembro | Miembro |
| andre@correo.com | hogarea123 | Miembro | Miembro |

En Casa Nainari los miembros pueden editar tareas; en Depa Obregón solo las ven. Esos correos no existen, así que «recuperar contraseña» se prueba con una cuenta registrada con un correo real.

## Cómo ejecutarlo

1. Clonar el repositorio y cambiar a la rama `firebase`.
2. Abrirlo en Android Studio y ejecutarlo en un emulador. La versión de depuración usa la API local (`http://10.0.2.2:8080`): déjala corriendo como se explica arriba. En Android 17 la app pide permiso para conectarse a dispositivos de la red local la primera vez que abre: acéptalo, porque sin él Android bloquea la conexión con la API local. La versión release no lo pide.
3. Tests: `./gradlew testDebugUnitTest :compartido:test` en la raíz y `./gradlew test` en `api/`.

## APK

`Hogarea.apk`, en la carpeta principal, es la versión release que apunta a la API en Render. Para generarlo:

```
./gradlew assembleRelease
cp app/build/outputs/apk/release/app-release.apk Hogarea.apk
```

La URL de la API pública se toma de `hogarea.urlApi` en `gradle.properties`.
