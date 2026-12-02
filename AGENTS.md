# Plan de desarrollo — Sistema de Micromovilidad UTP

**Curso:** Análisis y Diseño de Sistemas de Información · Sección 15223  
**Versión:** 1.1 · 01/12/2026  
**Objetivo:** completar un aplicativo web universitario demostrable, manteniendo el código que ya funciona y cubriendo los requerimientos del análisis y diseño.

## 1. Fuentes y situación actual

| Fuente | Contenido utilizado |
|---|---|
| `Avance Proyecto Final 3 - Analisis y Diseño (1).pdf` (actualizado) | RF/RNF (pp. 19–26), actores y CUS (pp. 26–34), modelos (pp. 34–49), arquitectura, diagramas y despliegue (pp. 49–61), prototipos de interfaz (pp. 62–69), implementación (pp. 70–72) y pruebas (pp. 72–75). |
| `Vistas del Proyecto micromovilidad UTP.docx` | Ocho prototipos: login, registro de usuario/vehículo, disponibilidad, ingreso, ticket QR, salida, contingencia y reportes. Son referencias visuales, no evidencia de vistas ya implementadas. |
| `ParticipaciónenClase6.pdf` | Arquitectura en tres capas, secuencia y comunicación de ingreso, componentes y despliegue en dos servidores (pp. 2–5). |
| `BD.sql` | Siete tablas del dominio, claves externas, índices y datos iniciales. |
| Avance de desarrollo en este chat | CRUD de usuarios con Thymeleaf y REST, configuración de seguridad, seeder de usuarios y autenticación por username/correo; propuesta de paginación, auditoría, pruebas y `.env`. |

**Estado de partida:** el checklist de este `AGENTS.md` fue actualizado por el equipo y deja marcadas como completadas las tareas de la base del proyecto (§14.1), incluidas configuración `.env`, paginación, seguridad, auditoría y pruebas. **Conservar esas marcas:** en esta revisión solo se contrastaron documentos y prototipos; no se inspeccionó el repositorio ni se ejecutaron pruebas. No dar por implementadas las vistas nuevas por aparecer en el PDF/Word.

## 2. Alcance y prioridades

### 2.1. MVP obligatorio

- Gestionar usuarios de la comunidad UTP y personal autorizado, con sus vehículos.
- Administrar campus, zonas y espacios de estacionamiento (slots).
- Consultar disponibilidad por campus, zona y tipo de vehículo.
- Registrar ingresos con asignación automática y ticket digital QR.
- Consultar los tickets propios desde el teléfono.
- Verificar y registrar salidas mediante QR o búsqueda asistida, conservando el historial.
- Alertar cuando no haya espacios compatibles y registrar incidencias de verificación.
- Mostrar reportes de ocupación, horas punta y permanencia.
- Aplicar autenticación, permisos, restricciones de propiedad y registro de responsables.

### 2.2. Límites del proyecto universitario

- Aplicación independiente; sin integración con UTP+class, carnet institucional real ni sistemas externos.
- Sin pagos, reservas, sensores IoT, barreras automáticas o aplicaciones móviles nativas.
- No requieren microservicios, Redis, WebSocket, alta disponibilidad real ni infraestructura costosa. Actualización del aforo tras cada operación y refresco periódico sencillo mediante JavaScript.
- Micromovilidad: bicicletas, scooters y vehículos ligeros autorizados. **Alcance por resolver:** el PDF actualizado presenta automóviles/motocicletas convencionales como *ampliación posible* (§Descripción de la empresa, p. 7), pero como *incluidos* en §3.8 (pp. 49–50). Para no aumentar el trabajo universitario sin acuerdo, mantener el MVP centrado en micromovilidad y preparar categorías/zonas independientes; activar el estacionamiento convencional solo si el equipo lo confirma. Nunca compartir cupos entre categorías incompatibles.
- Simular información institucional con datos ficticios. La verificación física y autorización de salida corresponden al vigilante; el sistema no las reemplaza.

### 2.3. Prioridades

| Prioridad | Entrega |
|---|---|
| P0 | Seguridad básica, modelo compatible, catálogos, vehículos, ingreso y salida transaccionales. |
| P1 | QR, búsqueda asistida, tickets propios, aforo, incidencias, reportes, pruebas y evidencias. |
| P2 | Pulido visual, exportación CSV/Excel/PDF e impresión del ticket (como muestran los prototipos), filtros avanzados, foto opcional y automatización de despliegue. |

Completar P0 y P1 antes de invertir tiempo en P2.

## 3. Arquitectura y stack

Conservar `com.example.proyecto`, Java 21, Spring Boot (versión declarada en el `pom.xml` actual), Maven, Spring Data JPA/Hibernate, PostgreSQL, Thymeleaf, Tailwind CSS 4 vía CDN del navegador, JavaScript nativo, Spring Security y BCrypt. JUnit/Mockito para pruebas; ZXing u otra biblioteca Java compatible para generar imágenes QR. Seleccionar una biblioteca de escaneo web compatible con navegador, manteniendo entrada manual como alternativa. No añadir librerías que dupliquen herramientas existentes.

```mermaid
flowchart TD
    A[Navegador usuario / garita] --> B[Thymeleaf y recursos JS/CSS]
    B --> C[Controladores MVC / REST]
    C --> D[Servicios de negocio y seguridad]
    D --> E[Repositorios Spring Data JPA]
    E --> F[(PostgreSQL)]
```

| Capa | Responsabilidad |
|---|---|
| Presentación | Vistas Thymeleaf, formularios, validaciones visuales, QR, alertas y paneles. |
| Negocio | Controladores HTTP, DTO, permisos, validaciones, asignación, cierre y reportes. |
| Persistencia | Entidades JPA, repositorios, restricciones y transacciones PostgreSQL. |

Estructura propuesta, ampliando la actual:

```text
src/main/java/com/example/proyecto/
  config/                 # Seguridad, JPA, configuración
  controller/             # MVC y REST; conservar UsuarioController y WebController
  dto/                    # Formularios, requests y responses
  enums/                  # Roles, permisos, tipo vehículo y estados
  exception/              # Errores REST y manejo de vistas
  model/                  # Entidades JPA
  repository/             # Consultas, paginación, bloqueos
  security/               # Autenticación y eventos
  seeder/                 # UsuarioSeeder y datos de demostración
  service/                # Usuarios, vehículos, catálogos, estacionamiento, QR, reportes
src/main/resources/
  templates/{auth,fragments,usuarios,vehiculos,campus,zonas,espacios,acceso,tickets,monitoreo,reportes,auditoria}/
  static/{css,js,images}/
  application.properties
  application-dev.properties
  application-prod.properties
src/test/                 # Unitarias, integración y perfil test
.env.example
README.md
```

Reutilizar los fragmentos de encabezado, menú lateral y mensajes del CRUD. Usar MVC para páginas y REST únicamente cuando aporte valor (escaneo, consulta de disponibilidad, etc.). Las reglas de negocio deben residir en servicios compartidos, no duplicarse en controladores.

## 4. Modelo de datos y compatibilidad con el SQL

### 4.1. Decisión de transición

`BD.sql` define `usuario(idusuario, nombre, documento, correo, rol)`, mientras que el módulo actual usa `usuarios(id, nombres, apellidos, correo, username, password, rol, activo, created_at, updated_at)`. No ejecutar `BD.sql` completo sobre la base existente: generaría otra tabla de usuarios y relaciones hacia ella, además de datos con identificadores fijos.

**Propuesta:** mantener `usuarios` e `id` como fuente única de identidad. Registrar **`documento`** (DNI u otro número de identidad) y **`codigo_utp`** en campos distintos, con validación de unicidad según corresponda: la nueva vista y CUS-05 permiten buscar por cualquiera de los dos. Añadir los atributos de alcance. Usar `nombres + apellidos` para el nombre completo. Conservar el resto de nombres físicos del SQL si se desea minimizar cambios; ajustar sus claves foráneas hacia `usuarios(id)` y usar tipos compatibles (`BIGINT` para referencias a `Long`). Actualizar el modelo lógico/físico del informe para reflejar la decisión. Una migración versionada o un script incremental revisado es suficiente; no es necesario incorporar Flyway obligatoriamente si complica el semestre.

### 4.2. Tablas y entidades

| Tabla / entidad | Atributos principales y ajustes propuestos |
|---|---|
| `usuarios` / Usuario | Campos actuales; añadir `codigo_utp` (identificador institucional), `tipo_documento`, `documento` (identidad, distinto del código UTP), `tipo_usuario` (ESTUDIANTE, DOCENTE, ADMINISTRATIVO), `campus_id` para personal de alcance local. `telefono` y `facultad` solo si se replica el formulario de referencia; `foto`/avatar opcional. Evitar exigir `codigo_utp` al personal externo que no lo tenga. |
| `vehiculo` / Vehiculo | `idvehiculo`, propietario FK, `tipo`, `serieplaca` única, `marca`; agregar `modelo` y `color` según el prototipo, `activo` y un identificador QR opaco único para entrada. |
| `campus` / Campus | `idcampus`, `nombre` único, `direccion`, `activo`. |
| `zona` / Zona | `idzona`, campus FK, `nombre`, `tipovehiculo`, `activo`; nombre único por campus. |
| `espacio` / Espacio | `idespacio`, zona FK, `codigo`, `estado`; código único por zona. |
| `ticket` / Ticket | `idticket`, usuario FK, vehículo FK, espacio FK, `codigoqr` único, `fechahoraingreso`, `fechahorasalida`, `estado`. |
| `movimiento` / Movimiento | `idmovimiento`, ticket FK, `tipo`, `fechahora`, responsable (preferir FK del usuario autenticado y conservar nombre/username como dato histórico si se requiere). Agregar `descripcion` para incidencias asociadas a ticket. |
| `audit_logs` / AuditLog | **No es tabla**: la auditoría administrativa se escribe en un archivo local (`logs/auditoria.log`, configurable con `AUDIT_LOG_FILE`) y se consulta en `/auditoria`. Complementa a `movimiento`; no lo sustituye. |

Relaciones del modelo: Usuario 1:N Vehículo; Usuario 1:N Ticket; Vehículo 1:N Ticket; Campus 1:N Zona; Zona 1:N Espacio; Espacio 1:N Ticket; Ticket 1:N Movimiento. La FK de responsable enlaza al operador. El campus de una visita deriva del espacio → zona → campus. No duplicar datos históricos innecesariamente ni mover un espacio a otra zona/campus cuando tenga historial; si deben reorganizarse, inhabilitarlo y crear otro.

### 4.3. Estados, reglas e integridad

| Entidad | Valores |
|---|---|
| TipoVehiculo | BICICLETA, SCOOTER, MOTO_LIGERA; AUTOMOVIL y MOTOCICLETA solo en zonas convencionales aprobadas. |
| EstadoEspacio | LIBRE, OCUPADO, MANTENIMIENTO. |
| EstadoTicket | ACTIVO, CERRADO. |
| TipoMovimiento | INGRESO, SALIDA, INCIDENCIA (con descripción). |

- Una visita activa por vehículo y por espacio; no admitir dos ingresos simultáneos sobre el mismo recurso.
- Un ticket solo puede corresponder a un vehículo de su propietario; comprobar en servicio. El ticket cerrado debe tener fecha de salida igual o posterior a la entrada; el activo no tiene salida.
- Un espacio en mantenimiento o de una zona/campus inactivo no se asigna. No pasar a mantenimiento un espacio ocupado. No editar a mano el estado OCUPADO/LIBRE para simular una entrada/salida.
- No eliminar físicamente usuarios, vehículos o catálogos vinculados con movimientos. Impedir inhabilitar recursos con visitas activas cuando ello impida su cierre.
- Almacenar fechas con `Instant`/`TIMESTAMPTZ` de ser posible; mostrar horas en `America/Lima`.
- Mantener índices de FKs y agregar restricciones `CHECK`, unicidad de códigos y, como protección adicional, índices únicos parciales de PostgreSQL:

```sql
CREATE UNIQUE INDEX uq_ticket_vehiculo_activo
    ON ticket (idvehiculo) WHERE estado = 'ACTIVO';
CREATE UNIQUE INDEX uq_ticket_espacio_activo
    ON ticket (idespacio) WHERE estado = 'ACTIVO';
```

Aplicar después de verificar que no existan datos inconsistentes. El cambio de ticket, espacio y movimiento debe pertenecer a una única transacción; usar bloqueos pesimistas de las filas (por ejemplo, `PESSIMISTIC_WRITE` en JPA) con un orden consistente, revalidación del espacio y el ticket, y restricciones de BD para manejar concurrencia.

### 4.4. Seeders

- Conservar `UsuarioSeeder` y el administrador de desarrollo; actualizar roles/documentos en el conjunto de prueba sin sobrescribir credenciales existentes.
- Crear seeders dependientes en orden: usuarios → campus → zonas → espacios → vehículos → ticket/movimiento de ejemplo solo si es útil.
- Utilizar códigos naturales o entidades recuperadas por repositorio, no asumir IDs 1, 2, etc. Insertar solo cuando no existan; segunda ejecución sin duplicados.
- El SQL adjunto propone dos campus (Lima Centro y Lima Norte), tres zonas, cuatro espacios y una visita activa. Usarlo como referencia, no como obligación de cargar las identidades de los integrantes. Usar cuentas ficticias.
- Para comenzar con inventario limpio, sembrar `LIBRE`/`MANTENIMIENTO`; si se siembra una visita activa, registrar su movimiento de ingreso y marcar el espacio ocupado en la misma transacción.
- Perfil `dev` únicamente, contraseña mediante `.env`, BCrypt, nunca datos de prueba en `prod`.

## 5. Seguridad y roles

Los documentos usan Usuario/Estudiante, Vigilante y Coordinador, mientras que el código ya contempla ADMIN, OPERADOR y USUARIO. Evitar duplicar significados: conservar `ADMIN`, `OPERADOR` (equivale a SEGURIDAD/VIGILANTE) y `USUARIO` (estudiante/docente/administrativo); agregar `COORDINADOR`. Si el equipo prefiere `SEGURIDAD`, migrar explícitamente OPERADOR al nuevo valor. El perfil académico se representa mediante `tipo_usuario`, no mediante roles con permisos iguales.

| Funcionalidad | USUARIO | OPERADOR | COORDINADOR | ADMIN |
|---|---|---|---|---|
| Consultar disponibilidad | Sí | Sí | Sí | Sí |
| Gestionar vehículos propios / consultar tickets propios | Sí | Propios si aplica | Propios si aplica | Propios si aplica |
| Buscar personas/vehículos/tickets para atención | No | Campus asignado | Campus asignado | Todos |
| Registrar ingreso/salida e incidencias | No | Campus asignado | Solo si se concede permiso | Según permiso administrativo |
| Gestionar zonas/espacios | No | No | Campus asignado | Todos |
| Gestionar campus y asignar roles | No | No | No (gestionar operadores de su campus si se habilita) | Sí |
| Consultar reportes / auditoría | No (solo historial propio) | Movimientos de garita según permiso | Campus asignado | Todos |

Permisos sugeridos en el enum actual: `VEHICULO_PROPIO`, `VEHICULO_GESTIONAR`, `DISPONIBILIDAD_LISTAR`, `INGRESO_REGISTRAR`, `SALIDA_REGISTRAR`, `CONTINGENCIA_BUSCAR`, `TICKET_PROPIO`, `INCIDENCIA_REGISTRAR`, `CAMPUS_GESTIONAR`, `ZONA_GESTIONAR`, `ESPACIO_GESTIONAR`, `REPORTE_LISTAR`. Conservar permisos de usuarios/auditoría ya definidos.

- Validar permisos en backend (rutas y servicios), propiedad del vehículo/ticket con identidad autenticada y alcance de campus. No confiar en IDs del cliente ni solo en botones ocultos.
- Mantener sesiones, BCrypt, CSRF y login por usuario/correo. El prototipo de acceso muestra **correo electrónico institucional** como campo visible: permitirlo sin retirar el inicio de sesión por username ya funcional. No introducir JWT si no hace falta.
- Para registro propio, si se habilita, el servidor debe asignar siempre USUARIO y no aceptar rol elegido por el solicitante. Sin integración UTP real, el registro y la verificación del código institucional serán simulados o asistidos por personal.
- No exponer contraseñas, hashes, códigos de credencial de otros titulares o datos personales en reportes. Al inhabilitar cuentas o modificar roles, invalidar la sesión previa o revalidar el acceso en cada petición protegida; priorizar esto para la demostración de seguridad.

## 6. Módulos, historias y criterios de aceptación

Las rutas son propuestas, adaptables a los patrones del CRUD existente. Los GET consultan; los POST/PATCH confirman cambios. Las operaciones críticas no son CRUD libre.

| Módulo | CUS/RF | Vistas y rutas principales | Se considera completo cuando… |
|---|---|---|---|
| Usuarios y vehículos | CUS-01 / RF-01, RF-02 | `/usuarios`, `/mis-vehiculos`, `/vehiculos`, `/vehiculos/nuevo` | Se valida identidad (`documento` y, si aplica, `codigo_utp`) y datos del vehículo (incluidos modelo y color); se puede presentar un formulario conjunto como el prototipo sin reemplazar el CRUD existente. El usuario gestiona vehículos propios y obtiene credencial QR; no modifica vehículos ajenos. |
| Disponibilidad | CUS-02 / RF-08 | `/disponibilidad`, `/api/disponibilidad` | Se muestran libres, ocupados y en mantenimiento filtrados por campus/zona/tipo; los resultados corresponden a la BD. |
| Ingreso vehicular | CUS-03 / RF-02, RF-03, RF-04 | `/acceso/ingreso`, POST `/acceso/ingreso/confirmar` | El vigilante identifica vehículo/propietario, verifica cupo, asigna uno compatible y confirma el ticket y movimiento; no hay duplicados ni ocupación extra. |
| Salida vehicular | CUS-04 / RF-02, RF-05, RF-06 | `/acceso/salida`, POST `/acceso/salida/confirmar` | QR localiza ticket activo, se muestran datos, se verifica físicamente y se confirma cierre y liberación atómicos. |
| Contingencia | CUS-05 / RF-07 | `/acceso/buscar`; búsqueda por documento, código UTP o serie/placa | Permite recuperar vehículo para ingreso o ticket activo para salida sin celular, con selector de criterio de búsqueda como en el prototipo; mantiene la verificación física y todas las validaciones. |
| Campus, zonas y espacios | CUS-06 / RF-08, RF-09 | `/campus`, `/zonas`, `/espacios`, `/monitoreo` | Se administran capacidades y mantenimiento; reporta saturación según categoría sin mezclar campus. |
| Reportes y auditoría | CUS-07 / RF-10 | `/reportes/ocupacion`, `/reportes/movimientos`, `/auditoria` | Permite fechas/campus/zona/tipo y muestra concurrencia, permanencia, incidencias y vigilante responsable. |
| Mis tickets | Complemento CUS-03/04 / RF-02, RF-05, RF-10 | `/mis-tickets`, `/mis-tickets/{id}` | Usuario ve solamente sus visitas activas e históricas y muestra el QR de salida desde celular; el prototipo también muestra ticket en modal con código, estado, titular, vehículo, ubicación y hora. Imprimir/descargar PDF es mejora P2. |

Clases principales adicionales: `VehiculoController/Service/Repository`, `CampusController/Service/Repository`, `ZonaController/Service/Repository`, `EspacioController/Service/Repository`, `AccesoController`, `EstacionamientoService`, `TicketRepository`, `MovimientoRepository`, `QrGeneratorService`, `MonitoreoController/Service`, `ReporteController/Service` y DTO para cada operación. Evitar crear un servicio distinto para cada detalle si no aporta claridad.

## 7. Flujos críticos de negocio

### 7.1. Ingreso (CUS-03)

1. Operador autenticado selecciona su campus y abre la vista de ingreso.
2. Escanea la credencial QR del vehículo o lo localiza por búsqueda asistida (documento, código UTP o serie/placa); visualiza titular, documento, código UTP si aplica, marca, modelo, color y serie/placa.
3. Comprueba la identidad físicamente; verifica usuario/vehículo activos y sin un ticket activo.
4. Selecciona zona compatible (o el sistema la determina) y confirma. El servicio vuelve a validar datos y disponibilidad dentro de la transacción.
5. Selecciona y bloquea un espacio libre compatible, genera ticket ACTIVO con código único, cambia espacio a OCUPADO y registra movimiento INGRESO con fecha y operador. Todo se confirma o revierte junto.
6. Muestra éxito, código de ticket, slot y hora; el titular lo ve en «Mis tickets».

Alternativas: usuario no encontrado/inactivo → rechazar; no hay cupo → aforo completo; doble ingreso → avisar que hay visita existente; error de persistencia → no generar ocupación parcial. Leer el QR por sí solo no crea un ticket.

### 7.2. Salida (CUS-04)

1. Operador escanea el QR del ticket activo o utiliza búsqueda por documento/serie.
2. El sistema muestra titular, vehículo, slot, datos de identificación y hora de ingreso. El operador verifica físicamente (foto opcional si se dispone de una autorizada).
3. Si los datos coinciden, pulsa «Confirmar salida»; el servicio vuelve a validar que el ticket pertenece al campus y sigue activo.
4. En una transacción, bloquea los recursos requeridos, registra fecha de salida, cierra el ticket, libera el mismo espacio y genera movimiento SALIDA.
5. Muestra confirmación y disponibilidad actualizada; la duración se calcula con las fechas del ticket.

Alternativas: QR inválido o ticket cerrado → no liberar nada; discrepancia → registrar INCIDENCIA asociada al ticket, informar al responsable y conservar ACTIVO/OCUPADO; fallo transaccional → revertir la operación. Los registros de incidencias no autorizan la salida.

```mermaid
stateDiagram-v2
    [*] --> LIBRE
    LIBRE --> OCUPADO: Ingreso confirmado
    OCUPADO --> LIBRE: Salida confirmada
    LIBRE --> MANTENIMIENTO: Inhabilitar
    MANTENIMIENTO --> LIBRE: Habilitar
```

### 7.3. Diferenciar las dos clases de QR

| QR | Uso y solución propuesta |
|---|---|
| Credencial de vehículo | Identificación para ingreso, código opaco por vehículo, generado por la aplicación. Se puede regenerar manualmente si se compromete. |
| Ticket activo | Código aleatorio único por visita para localizar el ticket durante la salida. Se invalida funcionalmente cuando el ticket queda CERRADO. |

No incorporar datos personales ni usar el código como prueba suficiente de propiedad. El documento RF-02 utiliza la palabra «dinámico»; para el MVP se genera un código nuevo por visita y se permite regenerar la credencial. Si el docente exige credenciales rotativas con caducidad, se definirá posteriormente sin cambiar la lógica del ticket. No depende de leer un carnet UTP real.

El lector de cámara funciona en entornos seguros (HTTPS o localhost); para la demo permitir entrada manual de código/lector USB tipo teclado. Cargar librerías localmente cuando sea viable para no depender de internet durante la exposición.

### 7.4. Contingencia sin conexión

La búsqueda asistida resuelve falta de teléfono, no falta de internet. Ante caída de red, el procedimiento académico puede ser manual: anotar hora, titular, vehículo, zona, espacio y responsable; al volver la conexión, un usuario autorizado concilia y registra operaciones verificando estados, evitando duplicados. No afirmar que una ocupación manual está sincronizada mientras no se registre. No implementar almacenamiento offline ni sincronización distribuida para esta versión.

## 8. Paneles y diseño de interfaz

| Pantalla | Contenido indispensable |
|---|---|
| Login | Correo institucional o username ya admitido, contraseña y mensajes de error; referencia visual: prototipo 1. |
| Inicio | Accesos rápidos y resumen según rol; menú lateral Inicio, Usuarios, Vehículos, Ingresos, Salidas, Espacios, Reportes y Configuración según permisos. |
| Gestión de usuarios | Conservar CRUD, roles, estados, paginación y búsqueda existentes; prototipo 2 propone formulario **conjunto de usuario y vehículo** con código UTP, nombres/apellidos, tipo/número de documento, correo, teléfono opcional, tipo/marca/modelo/color/serie del vehículo. |
| Mis vehículos | Lista, formulario, QR de identificación y estado; mostrar solamente registros del titular. |
| Campus/Zonas/Espacios | Listados y formularios; filtro por campus/zona, código, categoría, estado y mantenimiento. |
| Disponibilidad (prototipo 3) | Filtros campus/zona/tipo, cuatro indicadores (total, libres, ocupados, mantenimiento), resumen por zona, porcentaje de ocupación y rejilla/mapa esquemático de slots con leyenda. |
| Garita: ingreso (prototipo 4) | Búsqueda del usuario por código UTP/documento, tarjeta con datos de titular y vehículo, selección campus/zona, slot asignado, fecha/hora y botón de confirmación; ticket QR en modal (prototipo 5). |
| Garita: salida (prototipo 6) | Área para cámara/lectura QR, alternativa de código de ticket, datos del titular y vehículo, verificación física y acciones confirmar/cancelar o registrar incidencia. |
| Contingencia (prototipo 7) | Selector de búsqueda (código UTP, documento o datos del vehículo), resultado con ticket ACTIVO, titular/vehículo/ubicación y confirmación condicionada a comprobación física. |
| Mis tickets | Ticket activo destacado, QR, campus, zona, slot, hora y estado; historial; modal imprimible/PDF solo si alcanza el tiempo. |
| Panel de monitoreo | Tarjetas libres/ocupados/mantenimiento, porcentaje de ocupación, rejilla de espacios y alerta de saturación; filtro obligatorio por campus o selección global autorizada. |
| Reportes (prototipo 8) | Indicadores, filtros por fechas/campus/zona/tipo, gráfico de ocupación por horas, movimientos recientes, ocupación por zona y porcentaje global; exportaciones PDF/Excel opcionales. |
| Auditoría | Usuario, acción, entidad, descripción y fecha; acceso restringido. |

Usar Tailwind, componentes reutilizables y diseño responsivo. Los **ocho prototipos adjuntos** orientan el aspecto visual: menú lateral oscuro y acentos rojo/granate UTP, formularios en tarjetas, confirmaciones visibles e indicadores de estado verde (libre), rojo (ocupado) y ámbar (mantenimiento), siempre con texto. **Son propuestas, no capturas funcionales:** no cambiar Tailwind por Bootstrap solo porque aparezca en el texto del diagrama de componentes del PDF. En garita, usar botones amplios; en móvil, mostrar QR y datos mínimos sin desplazamiento horizontal.

**Cálculo del aforo:** capacidad habilitada = libres + ocupados; porcentaje = ocupados / capacidad habilitada × 100. Mostrar mantenimiento aparte y tratar capacidad 0 como «sin espacios habilitados». Saturación cuando no hay libres y existe al menos un habilitado. No sumar espacios de categorías incompatibles para aprobar un ingreso. Calcular desde las tablas, sin mantener contadores duplicados. Refresco de monitoreo cada 5–10 s y después de confirmaciones para demostrar disponibilidad cercana al tiempo real.

**Reportes mínimos:** total de ingresos/salidas por periodo, visitas activas, ocupación actual, distribución de ingresos por hora, promedios de duración solo de tickets cerrados (indicar que la franja se asigna por hora de ingreso), listado de incidencias y responsables. Para ocupación histórica, calcular visitas superpuestas con intervalos si el docente lo exige; no presentar la ocupación actual como histórica.

## 9. Backlog y orden de implementación

Estimación orientativa de 10 jornadas de desarrollo en equipo; puede adaptarse al cronograma real. No es una fecha comprometida.

| Fase / jornada | Trabajo y dependencias | Entregable verificable |
|---|---|---|
| F0 · 1 | Revisar código existente, unificar modelo de usuario, roles y `.env`; revisar pruebas. | Proyecto inicia sin comandos de variables; seeders y login funcionan. |
| F1 · 2 | Entidades y repositorios de dominio, constraints y seeders de campus/zonas/espacios. | Modelo físico alineado; datos reproducibles; CRUD de catálogos. |
| F2 · 3 | Vehículos, documento y código UTP diferenciados, modelo/color, propiedad, categorías y credencial QR. Depende F0–F1. | Vehículo registrado y QR visible; validación duplicados/propiedad, con formulario inspirado en el prototipo 2. |
| F3 · 4–5 | Servicio de estacionamiento: ingreso, salida, movimientos y bloqueos. Depende F1–F2. | Recorrido entrada/salida consistente y transaccional. |
| F4 · 6 | Interfaz garita, escáner, búsqueda asistida e incidencias; mis tickets. Depende F3. | Recorrido QR y alternativa manual. |
| F5 · 7 | Aforo, filtros, alertas, reportes y auditoría. Depende F1/F3. | Panel y reportes con datos de demostración. |
| F6 · 8–9 | Pruebas unitarias, integración PostgreSQL, seguridad, pruebas responsive; corrección de defectos. | Matriz con resultados reales y evidencias. |
| F7 · 10 | README, capturas, diagramas finales, demo y preparación de exposición. | Repositorio reproducible y APF3 actualizado. |

Organización sugerida para cinco integrantes (owner por bloque, revisar en conjunto): A: modelo/seeders/catálogos; B: seguridad y usuarios/vehículos; C: lógica de estacionamiento y QR; D: interfaz de garita, tickets y monitoreo; E: reportes, pruebas y evidencias. Coordinar contratos de DTO, estados y rutas antes del trabajo paralelo; cada cambio de modelo se comunica al equipo. Evitar subir `.env`, `target`, `node_modules` o credenciales.

## 10. Pruebas y criterios académicos

Utilizar JUnit 5/Mockito para reglas del servicio, Spring Boot Test + PostgreSQL de pruebas para persistencia/transacciones y MockMvc para controladores/permisos. Ejecutar `./mvnw test` (Windows: `.\mvnw.cmd test`) y documentar los resultados, sin usar `create-drop` en la base principal. Complementar con pruebas manuales de usuario.

| ID | CUS/RNF | Escenario | Resultado esperado |
|---|---|---|---|
| PR-01 | 01 / RNF-03 | Registrar persona/vehículo válido y duplicado (documento, código UTP si aplica y serie/placa). | Alta correcta; duplicado rechazado; dueño correcto. |
| PR-02 | 01 / RNF-03 | Login por username y correo; inactivo/contraseña incorrecta. | Autenticación solo válida; error controlado. |
| PR-03 | 03 | Ingreso en zona con cupo. | Ticket ACTIVO, slot OCUPADO, movimiento INGRESO. |
| PR-04 | 03 | Aforo completo, vehículo incompatible, inactivo o mantenimiento. | Rechazo sin cambios persistentes. |
| PR-05 | 03 / RNF-06 | Dos ingresos simultáneos al último espacio o mismo vehículo. | Solo uno tiene éxito; no hay doble asignación. |
| PR-06 | 04 | Salida válida por QR. | Ticket CERRADO con fecha, slot LIBRE, movimiento SALIDA. |
| PR-07 | 04 | QR inexistente/cerrado, doble confirmación o fallo de guardado. | Rechazo; no se libera otro espacio ni quedan cambios parciales. |
| PR-08 | 05 | Buscar por documento, código UTP y serie/placa como criterios distintos, sin celular. | Se recupera el registro correcto; conserva verificación física. |
| PR-09 | 04/05 | Vehículo/persona no coincide. | Incidencia registrada; ticket activo y espacio ocupado. |
| PR-10 | 02/06 | Filtros, mantenimiento y saturación por campus/zona/tipo. | Conteos correctos y alertas coherentes. |
| PR-11 | 07 | Reporte con visitas de horas y duraciones conocidas. | Totales y promedio coinciden con cálculo manual. |
| PR-12 | RNF-03 | Acceder a ticket ajeno o zona de otro campus. | 403/404 sin exponer datos. |
| PR-13 | RNF-03 | Operador solicita cambio de rol, POST sin CSRF. | Acceso rechazado. |
| PR-14 | RNF-01 | Medir confirmaciones de ingreso/salida con datos de prueba. | Meta digital < 2 s; registrar mediciones y condiciones. |
| PR-15 | RNF-04/05 | Login, QR y garita en escritorio y móvil. | Interfaz legible y operable; alternativa manual si no hay cámara. |
| PR-16 | RNF-06 | Reinicio/seeder repetido y revisión de estado. | Sin duplicados y ocupación consistente. |

Formato de evidencia: ID, fecha, versión/commit, precondiciones, datos, pasos, resultado esperado, resultado obtenido, estado (Aprobado/Fallido/No ejecutado), captura y responsable. El PDF actualizado presenta la matriz **CP-01 a CP-06** en §3.9.3 (pp. 72–75) con estado «Aprobado», pero esos rótulos **no demuestran ejecución real**; contrastar cada caso con pruebas y evidencia, o actualizarlo a «No ejecutado». La matriz detallada PR-01 a PR-16 de este plan sigue siendo útil para cobertura adicional. Los CUS de referencia son CUS-01 a CUS-07 (§3.1.2, p. 27).

| RNF | Meta indicada | Evidencia realista para la entrega |
|---|---|---|
| RNF-01 Rendimiento | Operación digital < 2 s; atención total < 15 s. | Cronometrar, por ejemplo, 10 ingresos y 10 salidas en entorno de demo, separar tiempo digital del control físico e informar promedio y máximo; no declarar cumplimiento sin medir. |
| RNF-02 Disponibilidad | 99,5 % en horario lectivo. | Verificar acceso durante la demo y recuperación/reinicio. Para acreditar el porcentaje se necesita monitoreo de un periodo real; dejarlo como meta del piloto. |
| RNF-03 Seguridad | Privacidad de tickets y roles. | Pruebas PR-02, 12, 13 y restricciones de campus/propiedad. |
| RNF-04 Usabilidad | Responsive y prototipo validado. | Capturas de móvil/garita y revisión de un flujo por compañeros. |
| RNF-05 Compatibilidad | Navegador moderno Android/iOS/Windows. | Probar los dispositivos disponibles, indicar explícitamente los no probados. |
| RNF-06 Integridad | Sincronización y 98 % de precisión física. | PR-03–07, 10, 16; comparar conteo real simulado con registro. En pruebas controladas exigir 100 % de consistencia lógica; el 98 % real es una meta del piloto. |

## 11. Despliegue y entrega al usuario final

- Desarrollo: PostgreSQL local, Java/Maven y Tailwind. Cada integrante copia `.env.example` → `.env`, configura sus credenciales y ejecuta `.\mvnw.cmd spring-boot:run` (o equivalente Linux). Si se requiere crear la base, documentar el comando y aplicar el script/migración sin borrar tablas existentes.
- CSS sin Node: las vistas cargan Tailwind CSS 4 desde el CDN del navegador (`https://cdn.jsdelivr.net/npm/@tailwindcss/browser@4`) y los estilos propios desde `/css/custom.css`. Para la demo sin internet, descargar el script del CDN y servirlo como recurso estático local.
- Proteger `.env` con `.gitignore`; usar configuración Spring desde `.env[.properties]` y perfiles `dev`, `test`, `prod`. Para seleccionar `dev` desde archivo, preferir `spring.profiles.active=dev` en `.env` o pasarlo explícitamente; verificar arranque sin variables de PowerShell. No usar `System.getenv()` para valores importados como propiedades.
- Demo: un equipo puede alojar aplicación y PostgreSQL como procesos separados. Empaquetar el JAR con Maven. El informe contempla dos nodos; mostrar una arquitectura lógica de app (Tomcat/Spring Boot) y datos (PostgreSQL), y si se exige demostrarla, usar dos contenedores o VMs con red interna. Dispositivos cliente acceden al servidor web; no directamente a PostgreSQL.
- Para el entorno de demostración remota y cámara móvil, HTTPS o mecanismo seguro equivalente; PostgreSQL restringido. Realizar al menos un respaldo y restauración de prueba si el tiempo lo permite. No afirmar alta disponibilidad por usar dos servidores.
- Preparar README con requisitos, configuración, instrucciones de BD, arranque, pruebas, roles de ejemplo y solución de incidencias comunes. Describir capacitación breve a vigilante/usuario/coordinador y propuesta de piloto en un campus; no presentar una instalación o validación institucional como realizada sin evidencia.

## 12. Documentación y demostración académica

Actualizar APF3 y Participación 6 únicamente donde el desarrollo final difiera del diseño:

- §3.8.5 (pp. 55–61): comprobar que el diagrama de componentes coincida con UI/Controladores/Servicios/Repositorios/BD, QR y autenticación; mantener **Tailwind** como implementación real aunque la descripción del PDF mencione Bootstrap.
- §3.8.2–3.8.4 (pp. 52–55): mantener coherentes los diagramas de **estructura compuesta**, **tiempo de salida** y **despliegue** con los servicios, transacciones y recursos realmente implementados (los 2 s son meta, no medición).
- Alinear diagramas de secuencia y comunicación de ingreso/salida: validación, transacción, cambio de slot y movimiento, éxito/error. El diagrama de Participación 6 muestra principalmente persistencia de ticket; añadir explícitamente la actualización de espacio y movimiento.
- Actualizar modelo conceptual, lógico, físico y CRC con campos agregados (no perder siete entidades principales); documentar auditoría adicional y alcance por campus.
- §3.9.1 (pp. 62–69): utilizar las **ocho vistas planteadas** del Word/PDF como referencia (login, registro conjunto, disponibilidad, ingreso, ticket QR, salida, contingencia y reportes), pero sustituirlas o diferenciarlas de **capturas reales del aplicativo** a medida que cada módulo se implemente; añadir vistas de catálogos y tickets propios si corresponde.
- §3.9.2: guía de implementación, credenciales ficticias, roles, capacitación, puesta en funcionamiento y piloto.
- §3.9.3 (pp. 72–75): validar realmente CP-01 a CP-06, corregir los estados «Aprobado» no sustentados y anexar evidencias; usar PR-01 a PR-16 como pruebas complementarias.
- Conclusiones, recomendaciones, bibliografía y evidencia de entrega a la organización solo si se produjo efectivamente; no inventar acuerdos, conformidades o cifras.

Guion sugerido de exposición: login de administrador → mostrar campus/zonas/slots → usuario registra vehículo y muestra QR → vigilante registra ingreso → usuario consulta ticket → demostrar aforo completo o doble ingreso rechazado → registrar salida por QR/búsqueda → mostrar slot libre y reporte con movimiento → demostrar un acceso no autorizado rechazado. Preparar datos de prueba antes de exponer; no depender de conectividad externa.

## 13. Decisiones a validar con el equipo

Estas preguntas no bloquean el inicio de catálogos y dominio; resolver antes de cerrar el respectivo módulo.

1. ¿La demo incluirá automóviles/motocicletas convencionales o solo micromovilidad? El PDF actualizado ofrece ambas lecturas (§Descripción de empresa frente a §3.8). Recomendación: demostrar bicicletas y scooters; habilitar las otras categorías solo por decisión expresa del equipo.
2. ¿Se permite autorregistro de estudiantes o el administrador registra cuentas? Recomendación: registro propio con rol USUARIO fijo y datos simulados, o alta asistida si falta tiempo.
3. ¿Se requiere foto real del titular? Recomendación: avatar o foto ficticia para la demo y verificación física con documento.
4. ¿La credencial de entrada debe rotar periódicamente o basta un QR por vehículo y un QR único por ticket? Recomendación: segundo enfoque para el MVP.
5. ¿El docente exige demostrar dos servidores físicos o basta aplicación y BD separadas en la arquitectura? Recomendación: demo local y despliegue en dos nodos como propuesta.
6. ¿Qué plazo y disponibilidad tienen los cinco integrantes? Ajustar las jornadas y responsables a la fecha de exposición.

## 14. Checklist de avance

**Criterio:** `[x]` = confirmado por el usuario en el desarrollo previo; `[ ]` = pendiente o aún sin evidencia de ejecución. Las tareas propuestas anteriormente no se consideran terminadas por haber recibido código de ejemplo. Marcar al comprobar su criterio de aceptación y guardar la evidencia correspondiente.

### 14.1. Base del proyecto

- [x] Proyecto Spring Boot, Java, Maven y PostgreSQL funcionando con Thymeleaf/Tailwind.
- [x] CRUD web de usuarios y API REST básica (registro, listado, edición y estado) funcionando según confirmación previa.
- [x] Seeder de usuarios implementado y ejecutado.
- [x] Administrador incluido en datos iniciales según la configuración indicada y login corregido.
- [x] Inicio de sesión por usuario/correo corregido y confirmado.
- [x] Verificar `.env`, `.env.example`, `.gitignore` y perfiles dev/test/prod sin variables manuales.
- [x] Verificar paginación y búsqueda en BD, validaciones y manejo global de excepciones.
- [x] Verificar BCrypt, roles/permisos actuales, CSRF y cierre de sesión.
- [x] Comprobar auditoría administrativa y fechas de creación/actualización.
- [x] Confirmar ejecución de pruebas existentes y base de pruebas independiente.

### 14.2. Modelo y catálogos (F0–F1)

- [ ] Unificar `usuario`/`usuarios`, nombres de columnas e IDs/FKs sin duplicar identidad.
- [ ] Incorporar documento y código UTP separados, tipo de usuario, alcance de campus y rol COORDINADOR.
- [x] Crear entidades, repositorios y restricciones de las seis tablas restantes del dominio. *(Código implementado; falta ejecutar el DDL en PostgreSQL y aplicar los índices únicos parciales de ticket activo.)*
- [x] Crear CRUD de campus, zonas y espacios; habilitación y mantenimiento. *(Vistas conectadas; falta ejecutarlo con PostgreSQL.)*
- [ ] Implementar seeders idempotentes de datos de demostración y comprobar consistencia. *(Seeder `DatosDemoSeeder` creado; falta ejecutarlo con PostgreSQL para comprobar la idempotencia.)*

> **Avance:** se crearon las entidades `Campus`, `Zona`, `Espacio`, `Vehiculo`, `Ticket` y `Movimiento`, sus enums, repositorios con bloqueos pesimistas, DTO, servicios y el seeder `DatosDemoSeeder`. Además se conectaron las vistas al backend (`CampusController`, `ZonaController`, `EspacioController`, `VehiculoController`, `MonitoreoController`, `AccesoController`, `TicketController` y `ReporteController`), se generan imágenes QR con ZXing, los formularios y filtros se envían por AJAX sin recargar la página y se ocultan menús/acciones según permisos. `DemoController` fue eliminado. Compila y pasan 51 pruebas sin PostgreSQL (servicios, consultas derivadas, plantillas, AJAX y QR). Pendiente: ejecutar el DDL y los seeders con PostgreSQL, aplicar los índices únicos parciales de tickets activos y probar los flujos reales de ingreso/salida con base de datos.

### 14.3. Vehículos y acceso (F2–F4)

- [x] CUS-01 / RF-01: gestión de vehículos, propietario, categoría, marca, modelo, color y serie/placa. *(Formularios separados de usuario y vehículo; el formulario conjunto del prototipo no se implementó.)*
- [x] RF-02: generar credencial QR y QR de ticket único; renderizar QR. *(ZXing; `/qr/{codigo}`.)*
- [x] CUS-03 / RF-03–04: ingreso, asignación de espacio compatible y registro transaccional.
- [x] CUS-04 / RF-05–06: salida, verificación, cierre y liberación en transacción.
- [x] Evitar visitas activas duplicadas, doble asignación y doble cierre. *(Bloqueos pesimistas y revalidación; índices únicos parciales pendientes en BD.)*
- [x] CUS-05 / RF-07: búsqueda asistida sin teléfono y registro de incidencias.
- [ ] Crear interfaz de garita y lector QR con alternativa manual. *(Interfaz y entrada manual/lector USB listas; lectura por cámara no implementada.)*
- [x] Crear consulta de tickets propios e historial desde móvil.
- [ ] Restringir permisos, propiedad, campus y sesiones ante cambios de estado/rol. *(Permisos y propiedad implementados; alcance por campus en `Usuario` pendiente.)*

### 14.4. Monitoreo y reportes (F5)

- [x] CUS-02 / RF-08: consulta de disponibilidad con filtros.
- [x] CUS-06 / RF-08–09: panel de espacios por estado, aforo y alertas de saturación.
- [x] CUS-07 / RF-10: reportes de concurrencia, permanencia, incidencias y responsables. *(Ocupación actual y promedio de tickets cerrados; concurrencia histórica por intervalos pendiente.)*
- [ ] Validar coherencia entre tickets activos, espacios y movimientos; sin contadores duplicados. *(Requiere ejecutar con PostgreSQL.)*

### 14.5. Calidad y entrega (F6–F7)

- [ ] Ejecutar PR-01 a PR-16 y registrar resultados reales, incluidos escenarios de concurrencia y seguridad.
- [ ] Medir rendimiento digital y verificar diseño responsive; documentar RNF no acreditados por falta de piloto.
- [ ] Documentar procedimiento de contingencia y conciliación manual.
- [ ] Preparar README, instrucciones reproducibles y datos de demostración ficticios.
- [ ] Actualizar diagrama de componentes, secuencia, comunicación, despliegue y modelo de datos.
- [ ] Incorporar pantallazos **reales** (distintos de los 8 prototipos), guía de implementación y resultados verificados de pruebas al APF3.
- [ ] Ensayar recorrido de demostración y preparar conclusiones/recomendaciones con evidencia.
- [ ] Entregar versión final del repositorio y documento académico; validar con docente/equipo.
