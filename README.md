# VITAIROS-M · Experiencia móvil de orientación y acompañamiento

Proyecto DSY1105 basado en el caso VITAIROS SpA (CITT Duoc UC Sede Valparaíso). Esta versión integra los microservicios propios de Bitácora y Agenda.

> MVP académico. Usa únicamente datos ficticios o sintéticos. No entrega diagnósticos ni reemplaza la atención profesional.

## Integrantes
- _Nombre Apellido_ (equipo N°_)
- _Nombre Apellido_

## Funcionalidades
- **Onboarding** con aviso de límites (orientación, no diagnóstico) y **login / creación de perfil** simulado (contraseña con hash SHA-256 + sal).
- **Inicio**: próximo paso sugerido, gráfico de 7 días, racha y accesos rápidos.
- **Registro emocional** validado (ánimo, área, nota) con detección de señales de riesgo que muestra líneas de ayuda.
- En **Bitácora** puedes crear, listar, editar y eliminar registros en el servicio Spring Boot. La lista conserva el filtro por área, la fecha, el ID y la opción de compartir.
- **Orientación**: chat conversacional simulado que persiste entre sesiones y sugiere próximos pasos.
- En **Agenda** puedes reservar, reprogramar, cancelar y eliminar citas con profesionales ficticios. El servidor impide choques de horario.
- **Recursos** locales, ejercicio de respiración y una sección de lecturas de Open Library que se carga mediante Retrofit.
- **Perfil y ajustes**: modo oscuro, recordatorios, hora validada, cargar/borrar datos sintéticos.

## Cumplimiento de la rúbrica
| Indicador | Dónde |
|---|---|
| IE 2.1.1 Interfaz y navegación | `ui/theme`, `ui/screen`, `navigation/AppNavigation.kt` (Material 3, barra inferior, transiciones) |
| IE 2.1.2 Formularios validados | 6 formularios: login, crear perfil, registro emocional, cita, hora de recordatorio, chat. Componente `CampoValidado` (íconos de error/éxito y mensajes) |
| IE 2.2.1 Validación desacoplada | `validacion/Validadores.kt` (lógica pura) + `StateFlow` en los ViewModel |
| IE 2.2.2 Animaciones | selector de ánimo, barras del gráfico, transiciones de navegación, indicador "escribiendo", respiración, tarjetas expandibles, `animateItem` |
| IE 2.3.1 Modularidad y persistencia | MVVM por capas (`model`, `data`, `domain`, `viewmodel`, `ui`); DataStore con JSON en `data/` |
| IE 2.3.2 GitHub y Trello | ver `docs/PLAN_TRABAJO.md` |
| IE 2.4.1 Recursos nativos | Notificaciones (permiso en tiempo de ejecución), marcador telefónico, vibración y compartir |

## Arquitectura
```
cl.duoc.vitairosm
├── model/        modelos y catálogos
├── validacion/   reglas de validación (sin dependencias de Android)
├── domain/       disponibilidad y motor de orientación
├── data/         DataStore + serialización JSON + datos sintéticos
├── util/         notificaciones, dispositivo, seguridad, formato
├── viewmodel/    estado de cada flujo
├── ui/           tema, componentes y pantallas (Compose + Material 3)
└── navigation/   rutas y NavHost
```

## Ejecutar

Sigue la [guía de integración por etapas](docs/INTEGRACION_BACKEND.md) para compilar y arrancar ambos servicios, conectar Android y probar el CRUD.

## Verificar la entrega técnica

La [guía de entrega técnica](docs/ENTREGA_TECNICA.md) incluye el endpoint externo, los comandos de cobertura, la compilación firmada y las comprobaciones en el emulador. El perfil y la autenticación simulada se guardan en el dispositivo.
