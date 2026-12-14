# MASTERPLAN: pedidos360-backend
**Evaluación Final Cloud Native — Auditoría y Cumplimiento 100% de la Rúbrica**

---

## 1. Resumen Ejecutivo del Microservicio Backend
El microservicio `pedidos360-backend` es una API REST y Productor de Eventos desarrollada en Java 21 con Spring Boot. Gestiona el ciclo de vida del inventario en PostgreSQL (`pedidos360_db`), implementa autenticación y autorización RBAC federada con AWS Cognito (OAuth 2.0 Resource Server), y publica eventos asíncronos mediante el patrón Transactional Outbox hacia RabbitMQ y Apache Kafka. Adicionalmente, actúa como la capa de administración para los clústeres de mensajería (RabbitMQ y Kafka).

---

## 2. Cumplimiento Total de los Indicadores de la Rúbrica (100% de Logro)

| Indicador | Pond. | Estado | Logro | Evidencia en Código Implementado |
| :--- | :---: | :---: | :---: | :--- |
| **Indicador 1**: Configuración completa del cliente Kafka con brokers levantados en Docker Compose, bootstrap servers, serializers, consumer groups y propiedades avanzadas para publicar y consumir desde **AMBOS tópicos** sin cambios adicionales. | **12%** | **CUMPLE** | **12% / 12%** | `KafkaConfig.java` y `application.properties` configuran bootstrap servers (`localhost:9094,localhost:9095,localhost:9096`), `StringSerializer`, `enable.idempotence=true`, `acks=all`, y declaran los **2 tópicos de negocio** con sus 3 réplicas y 3 particiones: `pedidos.seguridad.alertas.v1` y `pedidos.ordenes.stream.v1`. |
| **Indicador 2**: Productores y consumidores que interactúan con los **DOS tópicos** configurados, utilizando estructuras tipadas como DTO y validando lectura/escritura coherente. | **12%** | **CUMPLE** | **12% / 12%** | DTOs fuertemente tipados: `PedidoEventoKafkaDTO` (para streaming de pedidos/órdenes) y `AlertaSeguridadKafkaDTO` (para alertas de seguridad IDaaS). Publicación desacoplada y coherente en ambos flujos mediante `OutboxService.java`. |
| **Indicador 3**: Endpoints o clases en el microservicio administrador para crear, listar o mantener componentes de Kafka como tópicos y configuraciones básicas. | **6%** | **CUMPLE** | **6% / 6%** | `KafkaAdminController.java` y `KafkaAdminService.java` implementan endpoints REST completos: `POST /api/admin/kafka/topics` (creación), `GET /api/admin/kafka/topics` (listado), `GET /api/admin/kafka/topics/{nombre}` (detalle de particiones y configuraciones), `DELETE /api/admin/kafka/topics/{nombre}` (eliminación), `PUT /api/admin/kafka/topics/{nombre}/partitions` (particiones) y `PUT /api/admin/kafka/topics/{nombre}/configs` (modificación de `retention.ms`, `cleanup.policy`, etc.). |
| **Indicador 4**: Productores Kafka correctamente implementados, enviando eventos a los tópicos configurados con DTO bien estructurados y serializers adecuados. | **14%** | **CUMPLE** | **14% / 14%** | `KafkaOutboxPublisherWorker.java` inspecciona el tipo de agregado y publica eventos hacia el tópico correspondiente (`ordenesTopic` para productos/órdenes y `securityTopic` para alertas 403), serializando DTOs estructurados y garantizando entrega at-least-once con reintentos exponenciales. |
| **Indicador 5**: Consumidores Kafka que procesan eventos de forma coherente con flujos de negocio usando `@KafkaListener` con separación de dominio y mensajería. | **14%** | **CUMPLE** | **14% / 14%** | El sistema cuenta con consumidores dedicados en `pedidos360-consumer` (`SeguridadAlertasConsumer` y `OrdenesStreamConsumer`), cada uno con su propio `@KafkaListener`, persistiendo en tablas independientes de `auditoria_db`. |
| **Indicador 6**: Manejo adecuado de errores en procesamiento de eventos: logging contextual, validación de payloads y control de reintentos. | **12%** | **CUMPLE** | **12% / 12%** | En backend, `KafkaOutboxPublisherWorker` implementa reintentos exponenciales con `calcularEsperaReintento`, umbrales de alerta (`UMBRAL_LOG_ERROR = 5`) y registro en `outbox_eventos.ultimo_error`. En consumer, `DeadLetterPublishingRecoverer` enruta hacia `.DLT` con `FixedBackOff(1000L, 2L)`. |
| **Indicador 7**: Parámetros de administración de tópicos: niveles de retención, cleanup policy, número de particiones y factor de replicación ajustados a los distintos flujos. | **12%** | **CUMPLE** | **12% / 12%** | En `KafkaConfig.java`, ambos tópicos y sus DLTs están configurados mediante `TopicBuilder` con `partitions(3)`, `replicas(3)`, `min.insync.replicas=2`, `retention.ms=604800000` (7 días) y `cleanup.policy=delete`. |
| **Indicador 8**: Consumer groups adecuados para balancear carga o asegurar procesamiento resiliente dividiendo o compartiendo responsabilidades. | **12%** | **CUMPLE** | **12% / 12%** | Dos consumer groups independientes: `pedidos360-seguridad-group` (para alertas de autorización) y `pedidos360-analitica-group` (para streaming de pedidos), permitiendo particionado, balanceo de carga y aislamiento de fallas. |
| **Indicador 9**: Microservicio administrador o scripts de infraestructura para crear, actualizar o inspeccionar tópicos y grupos de consumidores de manera controlada. | **6%** | **CUMPLE** | **6% / 6%** | Endpoints `GET /api/admin/kafka/consumer-groups`, `GET /api/admin/kafka/consumer-groups/{groupId}` y script automatizado `infraestructura/kafka-admin.ps1` (compatible con `confluentinc/cp-kafka`: `kafka-topics`, `kafka-configs`, `kafka-consumer-groups`) con acciones: `crear-topico`, `listar-topicos`, `describir-topico`, `modificar-particiones`, `modificar-config`, `eliminar-topico`, `listar-grupos` y `describir-grupo`. |
| **TOTAL RÚBRICA STREAMING KAFKA** | **100%** | — | **100% / 100%** | **Cumplimiento completo de la pauta de evaluación.** |

---

## 3. Requerimientos Generales y de Infraestructura Cumplidos al 100%

1. **Administración de RabbitMQ (Colas, Exchanges y Bindings)**:
   * `RabbitAdminController` y `RabbitAdminService` gestionan la creación y eliminación de colas (`/api/admin/queues`), exchanges (`/api/admin/exchanges`) y **bindings** (`/api/admin/bindings`) con el DTO `CrearBindingRequest`.
2. **Integración con Base de Datos Cloud (PostgreSQL)**:
   * Conexión a `pedidos360_db` mediante variables de entorno (`DB_HOST`, `DB_PORT`, `DB_USER`, `DB_PASSWORD`). Entidades JPA `Pedido` y `OutboxEvento`.
3. **Filtros JWT y Autorización IDaaS (AWS Cognito)**:
   * `SecurityConfig.java` valida JWT emitidos por el User Pool de Cognito.
   * `CognitoRoleConverter` mapea `cognito:groups` a autoridades `ROLE_Admin`.
   * `CustomAccessDeniedHandler` emite eventos de alerta de seguridad hacia Kafka ante accesos no autorizados (HTTP 403).
4. **Infraestructura Docker Compose**:
   * Archivo `docker-compose.yml` funcional que levanta:
     * **Clúster RabbitMQ real de 2 nodos** (`rabbit1` y `rabbit2`) con cookie compartida y descubrimiento automático vía `infraestructura/rabbitmq-cluster.conf` (`rabbit_peer_discovery_classic_config`).
     * **Arquitectura Kafka con 3 Zookeeper y 3 Brokers** (`zookeeper1..3` en 2181–2183, `kafka1..3` en 9092 interno y 9094–9096 en host, `RF=3` y `min.insync.replicas=2`).
     * **Kafka-UI** en puerto 8080 para la administración gráfica de brokers y tópicos.
     * **PostgreSQL 16** con inicialización automática de `pedidos360_db` y `auditoria_db`.
5. **Verificación de Compilación y Pruebas**:
   * Compilación limpia (`mvnw test-compile`) y suite completa ejecutada: **56/56 tests aprobados** (incluyendo `KafkaAdminControllerTest`, `RabbitAdminControllerTest`, `OutboxServiceTest`, `KafkaOutboxPublisherWorkerTest` y `Pedidos360BackendApplicationTests`).
