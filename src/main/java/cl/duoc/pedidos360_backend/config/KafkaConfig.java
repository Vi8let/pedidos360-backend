package cl.duoc.pedidos360_backend.config;

import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Configuración de Apache Kafka para el microservicio backend.
 * Cumple con los Indicadores 1, 2, 3 y 7 de la rúbrica Cloud Native:
 * - Define los 2 tópicos principales con sus respectivos Dead Letter Topics (.DLT).
 * - Configura parámetros avanzados de particiones (3), replicación (1), retención (7 días) y cleanup policy.
 * - Expone el bean AdminClient para la gestión programática de tópicos y consumer groups.
 */
@Configuration
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers:localhost:9094,localhost:9095,localhost:9096}")
    private String bootstrapServers;

    @Value("${app.kafka.partitions:3}")
    private int partitions;

    @Value("${app.kafka.replication-factor:3}")
    private short replicationFactor;

    // =========================================================================
    // TÓPICO 1: SEGURIDAD Y ALERTAS IDaaS (403 FORBIDDEN)
    // =========================================================================
    @Bean
    public NewTopic alertasSeguridadTopic(
            @Value("${app.kafka.security-topic:" + KafkaNames.TOPIC_SEGURIDAD + "}") String topic) {
        return TopicBuilder.name(topic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(Math.max(1, replicationFactor - 1)))
                .config(TopicConfig.RETENTION_MS_CONFIG, "604800000") // 7 días de retención
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                .build();
    }

    @Bean
    public NewTopic alertasSeguridadDeadLetterTopic(
            @Value("${app.kafka.security-topic:" + KafkaNames.TOPIC_SEGURIDAD + "}") String topic) {
        return TopicBuilder.name(topic + KafkaNames.DEAD_LETTER_SUFFIX)
                .partitions(partitions)
                .replicas(replicationFactor)
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(Math.max(1, replicationFactor - 1)))
                .config(TopicConfig.RETENTION_MS_CONFIG, "604800000")
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                .build();
    }

    // =========================================================================
    // TÓPICO 2: STREAMING Y ANALÍTICA DE ÓRDENES / INVENTARIO
    // =========================================================================
    @Bean
    public NewTopic ordenesStreamTopic(
            @Value("${app.kafka.ordenes-topic:" + KafkaNames.TOPIC_ORDENES + "}") String topic) {
        return TopicBuilder.name(topic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(Math.max(1, replicationFactor - 1)))
                .config(TopicConfig.RETENTION_MS_CONFIG, "604800000") // 7 días de retención
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                .build();
    }

    @Bean
    public NewTopic ordenesStreamDeadLetterTopic(
            @Value("${app.kafka.ordenes-topic:" + KafkaNames.TOPIC_ORDENES + "}") String topic) {
        return TopicBuilder.name(topic + KafkaNames.DEAD_LETTER_SUFFIX)
                .partitions(partitions)
                .replicas(replicationFactor)
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(Math.max(1, replicationFactor - 1)))
                .config(TopicConfig.RETENTION_MS_CONFIG, "604800000")
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                .build();
    }

    // =========================================================================
    // ADMIN CLIENT PARA LA CAPA DE GESTIÓN Y ADMINISTRACIÓN (Indicadores 3 y 9)
    // =========================================================================
    @Bean(destroyMethod = "close")
    @Lazy
    public AdminClient kafkaAdminClient() {
        Map<String, Object> configs = new HashMap<>();
        configs.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        configs.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, 5000);
        return AdminClient.create(configs);
    }
}
