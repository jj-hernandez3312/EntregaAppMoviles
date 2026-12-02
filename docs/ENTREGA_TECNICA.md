# Entrega técnica de VITAIROS-M 1.1

## 1. Levantar el backend y comprobar Android

Sigue la [guía de integración](INTEGRACION_BACKEND.md) para iniciar Bitácora en el puerto 8081 y Agenda en el 8082. Ejecuta la app en Android Studio. Para probar el APK firmado, instálalo en un emulador limpio o en uno con una versión anterior firmada con la misma clave.

En **Bitácora**, crea un registro ficticio, edítalo y elimínalo. En **Agenda**, reserva, reprograma y cancela una cita. Reinicia los servicios y comprueba que los datos conservados vuelvan a aparecer. Si pruebas en un teléfono conectado por USB, configura sus direcciones y el reenvío de puertos según la guía de integración.

## 2. Probar Open Library

Abre **Perfil → Recursos informativos → Lecturas de Open Library**. La app consulta `GET https://openlibrary.org/search.json` mediante Retrofit. Envía una consulta predeterminada según el tema y solicita solo `key`, `title` y `author_name`, con un máximo de ocho resultados. Muestra hasta seis fichas válidas y ofrece un botón para abrir cada ficha original. La sección conserva en memoria los resultados por tema durante cinco minutos y permite reintentar ante un error.

La llamada externa se hace desde Android. Bitácora y Agenda siguen usando sus propios servicios y bases de datos. Para comprobarlo, detén ambos microservicios y vuelve a entrar a Recursos. También puedes desactivar temporalmente Internet para comprobar el mensaje de error y ver que los recursos locales siguen disponibles. [API de búsqueda de Open Library](https://openlibrary.org/dev/docs/api/search)

## 3. Generar y verificar cobertura

Ejecuta estos comandos en PowerShell desde la raíz.

```powershell
.\gradlew.bat :app:koverHtmlReportDebug :app:koverXmlReportDebug :app:koverVerifyDebug
```

Kover mide cobertura de líneas en la lógica de Android. El alcance incluye `data`, `data.remote`, `domain`, `model`, `validacion`, `viewmodel`, `Formato` y `Seguridad`. La verificación de Gradle requiere **80%** en ese alcance. El informe muestra líneas y ramas por paquete. Las pantallas Compose, la navegación y los adaptadores del sistema quedan fuera de esta medición de lógica.

Para incluir las pruebas de contrato con servicios reales, inicia ambos microservicios antes de ejecutar las tareas y activa las siguientes variables.

```powershell
$env:VITAIROS_TEST_BITACORA_URL = 'http://127.0.0.1:8081/'
$env:VITAIROS_TEST_AGENDA_URL = 'http://127.0.0.1:8082/'
$env:VITAIROS_TEST_OPENLIBRARY = '1'
.\gradlew.bat :app:koverHtmlReportDebug :app:koverXmlReportDebug :app:koverVerifyDebug --rerun-tasks
```

## 4. Regenerar el APK firmado

El almacén de firma académica se entrega por separado. Extrae el ZIP privado y usa la ruta del archivo `vitairos-academico.jks` y la contraseña que lo acompaña. La configuración de Gradle utiliza el alias `vitairos-academico`. Mantén el almacén y su contraseña fuera del código fuente.

```powershell
$env:VITAIROS_SIGNING_KEYSTORE = 'C:\ruta\vitairos-academico.jks'
$env:VITAIROS_SIGNING_PASSWORD = (Get-Content 'C:\ruta\clave-local.txt' -Raw).Trim()
try {
    .\gradlew.bat :app:assembleRelease --no-configuration-cache
} finally {
    Remove-Item Env:VITAIROS_SIGNING_PASSWORD, Env:VITAIROS_SIGNING_KEYSTORE
}
```

El archivo generado queda en `app/build/outputs/apk/release/app-release.apk`. Verifica la firma con la herramienta `apksigner` de Android SDK Build Tools.

```powershell
apksigner verify --verbose --print-certs .\app\build\outputs\apk\release\app-release.apk
```

La huella SHA-256 del certificado debe coincidir con la evidencia entregada. [Verificación de APK con apksigner](https://developer.android.com/tools/apksigner)
