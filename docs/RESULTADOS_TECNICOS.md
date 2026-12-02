# Resultados de la entrega técnica

- Cobertura de líneas de la lógica Android: **96,71%** (912 de 943 líneas).
- Pruebas unitarias Android: 23 aprobadas. Las 3 pruebas de contrato se ejecutaron por separado.
- Pruebas de contrato: 3 aprobadas contra los servicios Spring Boot y Open Library.
- Backend: 5 pruebas aprobadas. Bitácora y Agenda conservaron sus datos tras reiniciar los servicios.
- APK 1.1: firmado y verificado. La huella coincide con el certificado público del almacén académico.
- Ramas registradas por Kover: 327 de 391 (83.63%).

El informe detallado incluye repositorios, clientes remotos, validación, modelos, lógica de dominio y ViewModels. Abre el [informe HTML](../evidencia/cobertura/index.html) o consulta el [informe XML](../evidencia/cobertura.xml). Los resultados JUnit se incluyen como XML en `evidencia/`.

La [verificación de firma](FIRMA_APK.txt) contiene la huella SHA-256 del certificado y del APK.

La comprobación visual queda para un emulador o teléfono disponible. El dispositivo virtual de este entorno quedó sin conexión con ADB durante el arranque.
