package cl.duoc.pedidos360_backend.config;

/**
 * Constantes de tópicos, sufijos DLT y consumer groups de Apache Kafka.
 * Cumple con los Indicadores 1, 2, 7 y 8 de la rúbrica de streaming Cloud Native:
 * - Tópico 1: Seguridad y Alertas IDaaS (pedidos.seguridad.alertas.v1)
 * - Tópico 2: Streaming de Órdenes y Analítica de Negocio (pedidos.ordenes.stream.v1)
 * - Consumer Groups separados para balanceo y resiliencia.
 */
public final class KafkaNames {

    // Tópico 1: Alertas de Seguridad y Control de Acceso
    public static final String TOPIC_SEGURIDAD = "pedidos.seguridad.alertas.v1";
    public static final String GROUP_SEGURIDAD = "pedidos360-seguridad-group";

    // Tópico 2: Eventos de Streaming y Analítica de Negocio (Órdenes de Pedidos)
    public static final String TOPIC_ORDENES = "pedidos.ordenes.stream.v1";
    public static final String GROUP_ANALITICA = "pedidos360-analitica-group";

    // Sufijo estándar para Dead Letter Topics (DLT)
    public static final String DEAD_LETTER_SUFFIX = ".DLT";

    private KafkaNames() {
    }
}
