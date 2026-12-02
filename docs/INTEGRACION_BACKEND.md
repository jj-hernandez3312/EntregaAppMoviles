# Integración por etapas de VITAIROS-M

## 1. Preparar el proyecto

Abre la carpeta raíz `VITAIROS-M` en Android Studio. La app está en `app/`. Los microservicios están en `backend/bitacora/` y `backend/agenda/`. Para el backend necesitas Java 17 o posterior. El proyecto incluye Maven Wrapper y Gradle Wrapper. La primera compilación descarga dependencias. Usa un emulador de Android Studio para la prueba inicial.

## 2. Compilar y levantar Spring Boot

Ejecuta estos comandos en PowerShell desde la raíz del proyecto.

```powershell
cd backend
.\mvnw.cmd verify
```

Esto comprueba los endpoints con JUnit y MockMvc y genera dos JAR. Abre **dos terminales** en la carpeta `backend` y deja ambos servicios abiertos.

```powershell
# Terminal 1
java -jar .\bitacora\target\bitacora-1.0.0.jar
```

```powershell
# Terminal 2
java -jar .\agenda\target\agenda-1.0.0.jar
```

Comprueba el arranque en otra terminal.

```powershell
Invoke-RestMethod 'http://127.0.0.1:8081/api/registros/estado'
Invoke-RestMethod 'http://127.0.0.1:8082/api/citas/estado'
```

Ambos deben mostrar `estado = ok`. Cada servicio crea su propia base H2 en disco bajo `backend/data/`. Usa el mismo directorio de ejecución al reiniciar para leer los archivos existentes. Puedes definir `VITAIROS_DATA_DIR` con una ruta absoluta. Los puertos se pueden cambiar con `VITAIROS_BITACORA_PORT` y `VITAIROS_AGENDA_PORT`. Los servicios escuchan en `127.0.0.1` por defecto. Mantén esta instalación académica local y usa datos sintéticos. El identificador de instalación separa los datos de demostración y el acceso al servidor se limita al equipo de desarrollo.

## 3. Conectar Android

Ejecuta la configuración **app** en el emulador. La app usa las direcciones de esta tabla.

| Servicio | Dirección desde Android Emulator |
|---|---|
| Bitácora | `http://10.0.2.2:8081/` |
| Agenda | `http://10.0.2.2:8082/` |

`10.0.2.2` apunta al equipo que hospeda el emulador. Desde PowerShell en el equipo, usa `127.0.0.1`. Si cambias los puertos, configura las propiedades siguientes en `gradle.properties` y vuelve a sincronizar. [Red de Android Emulator](https://developer.android.com/studio/run/emulator-networking-address)

```properties
vitairosBitacoraUrl=http://10.0.2.2:8081/
vitairosAgendaUrl=http://10.0.2.2:8082/
```

Para un **teléfono físico por USB**, activa la depuración USB y comprueba que el teléfono aparezca en `adb devices`. Ejecuta `adb reverse tcp:8081 tcp:8081` y `adb reverse tcp:8082 tcp:8082`, cambia las dos URLs a `http://127.0.0.1:8081/` y `http://127.0.0.1:8082/`, y vuelve a instalar la app desde Android Studio. Emulador y teléfono requieren sus respectivas URLs al compilar. La configuración de red permite HTTP solo para las direcciones locales indicadas.

## 4. Probar el flujo completo desde la app

1. Acepta el aviso y crea un perfil ficticio. El perfil, las preferencias y el chat siguen usando el almacenamiento local.
2. En **Bitácora**, crea un registro ficticio, vuelve a la lista y usa los botones de editar y eliminar de la tarjeta. Comprueba que editar conserve la fecha original.
3. En **Agenda**, reserva un horario futuro, abre **Editar cita** y cámbialo. Comprueba que aparece el cambio. **Cancelar cita** conserva la ficha y libera el horario. El botón de papelera elimina la ficha.
4. Guarda un registro y una cita, reinicia sus servicios desde la misma carpeta y vuelve a abrir Bitácora y Agenda. Los datos deben seguir visibles. **Inicio** también usa estos resultados remotos.
5. Detén un servicio y vuelve a su pantalla para comprobar el mensaje y **Reintentar**. Reinicia el servicio y vuelve a intentar. Si se interrumpe un guardado, el formulario conserva lo escrito.
6. Si instalas sobre una versión anterior con la misma firma y con sus datos, abre **Perfil → Importar datos locales al servidor**. La importación histórica se puede repetir sin duplicar IDs y conserva ediciones ya realizadas en el servidor. Un error mantiene los datos de origen para reintentar. En **Cargar datos** puedes insertar ejemplos nuevos para la demostración.

## 5. Rutas y comprobación técnica

`X-Instalacion` es un UUID creado la primera vez por Android y guardado en DataStore. Se requiere en cada ruta de datos. Las rutas de estado son públicas en el servidor local.

| Método | Bitácora · puerto 8081 | Agenda · puerto 8082 |
|---|---|---|
| GET | `/api/registros/estado` | `/api/citas/estado` |
| GET | `/api/registros` y `/api/registros/{id}` | `/api/citas` y `/api/citas/{id}` |
| POST | `/api/registros` | `/api/citas` |
| PUT | `/api/registros/{id}` | `/api/citas/{id}` |
| PATCH | | `/api/citas/{id}/cancelacion` |
| DELETE | `/api/registros/{id}` y `/api/registros` | `/api/citas/{id}` y `/api/citas` |
| POST | `/api/registros/importacion` | `/api/citas/importacion` |

El cuerpo de un registro incluye `id`, `animo`, `dominio`, `nota` y `fechaMillis`. El cuerpo de una cita incluye `id`, `profesionalId`, `fecha` (AAAA-MM-DD), `hora` (HH:MM), `motivo`, `estado`, `creadaMillis` y `recordatorio`. Una cita nueva queda confirmada al reservar el horario. Una solicitud que intenta ocupar un horario reservado recibe HTTP 409. Si una reprogramación falla, la transacción conserva la reserva anterior.

Desde la raíz ejecuta `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` para probar y compilar Android. En Windows usa el JDK configurado para Gradle en Android Studio.

Con ambos servicios activos, ejecuta las dos pruebas de contrato Retrofit desde PowerShell en la raíz de VITAIROS-M.

```powershell
$env:VITAIROS_TEST_BITACORA_URL = 'http://127.0.0.1:8081/'
$env:VITAIROS_TEST_AGENDA_URL = 'http://127.0.0.1:8082/'
.\gradlew.bat :app:testDebugUnitTest --rerun-tasks
```

Para generar el informe de cobertura y compilar una versión firmada, sigue la [guía de entrega técnica](ENTREGA_TECNICA.md).
