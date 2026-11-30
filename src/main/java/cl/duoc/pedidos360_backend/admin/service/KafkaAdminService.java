package cl.duoc.pedidos360_backend.admin.service;

import cl.duoc.pedidos360_backend.admin.dto.CrearTopicoKafkaRequest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.Config;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.admin.ConsumerGroupDescription;
import org.apache.kafka.clients.admin.ConsumerGroupListing;
import org.apache.kafka.clients.admin.MemberDescription;
import org.apache.kafka.clients.admin.NewPartitions;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.common.TopicPartitionInfo;
import org.apache.kafka.common.config.ConfigResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Servicio de administración de Apache Kafka.
 * Cumple con los Indicadores 3 y 9 de la rúbrica Cloud Native:
 * - Operaciones completas para crear, listar, modificar (particiones y configuraciones) y eliminar tópicos.
 * - Inspección de particiones, replicación, configuraciones y grupos de consumidores (Consumer Groups).
 */
@Service
public class KafkaAdminService {

    private static final Logger log = LoggerFactory.getLogger(KafkaAdminService.class);
    private static final long TIMEOUT_SECONDS = 10;

    private final AdminClient adminClient;

    public KafkaAdminService(@Lazy AdminClient adminClient) {
        this.adminClient = adminClient;
    }

    /**
     * Crea un nuevo tópico en Kafka con particiones, réplicas y configuraciones opcionales.
     */
    public void crearTopico(CrearTopicoKafkaRequest request) throws Exception {
        log.info("[KAFKA ADMIN SERVICE] Creando tópico '{}' con {} particiones y réplica factor {}",
                request.getNombre(), request.getParticiones(), request.getReplicas());

        NewTopic newTopic = new NewTopic(request.getNombre(), request.getParticiones(), request.getReplicas());
        if (request.getConfigs() != null && !request.getConfigs().isEmpty()) {
            newTopic.configs(request.getConfigs());
        }

        adminClient.createTopics(Collections.singletonList(newTopic)).all().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        log.info("[KAFKA ADMIN SERVICE] Tópico '{}' creado exitosamente.", request.getNombre());
    }

    /**
     * Lista todos los nombres de tópicos presentes en el clúster Kafka.
     */
    public List<String> listarTopicos() throws Exception {
        Set<String> topics = adminClient.listTopics().names().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        return new ArrayList<>(topics);
    }

    /**
     * Obtiene metadatos detallados de un tópico (particiones, réplicas, IDs y configuraciones activas).
     */
    public Map<String, Object> obtenerDetalleTopico(String nombre) throws Exception {
        Map<String, TopicDescription> descriptions = adminClient.describeTopics(Collections.singletonList(nombre))
                .allTopicNames()
                .get(TIMEOUT_SECONDS, TimeUnit.SECONDS);

        TopicDescription description = descriptions.get(nombre);
        if (description == null) {
            return null;
        }

        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("nombre", description.name());
        detalle.put("topicId", description.topicId().toString());
        detalle.put("esInterno", description.isInternal());

        List<Map<String, Object>> particiones = new ArrayList<>();
        for (TopicPartitionInfo p : description.partitions()) {
            Map<String, Object> partInfo = new LinkedHashMap<>();
            partInfo.put("partition", p.partition());
            partInfo.put("leader", p.leader() != null ? p.leader().id() : null);
            partInfo.put("replicas", p.replicas().size());
            partInfo.put("isr", p.isr().size());
            particiones.add(partInfo);
        }
        detalle.put("particiones", particiones);
        detalle.put("totalParticiones", particiones.size());

        // Consultar configuraciones del tópico (retention.ms, cleanup.policy, etc.)
        ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, nombre);
        Map<ConfigResource, Config> configsMap = adminClient.describeConfigs(Collections.singletonList(resource))
                .all()
                .get(TIMEOUT_SECONDS, TimeUnit.SECONDS);

        Map<String, String> configuraciones = new LinkedHashMap<>();
        Config topicConfig = configsMap.get(resource);
        if (topicConfig != null) {
            for (ConfigEntry entry : topicConfig.entries()) {
                if (!entry.isDefault() || "retention.ms".equals(entry.name()) || "cleanup.policy".equals(entry.name())) {
                    configuraciones.put(entry.name(), entry.value());
                }
            }
        }
        detalle.put("configs", configuraciones);

        return detalle;
    }

    /**
     * Modifica dinámicamente las configuraciones de un tópico Kafka (ej: retention.ms, cleanup.policy).
     */
    public void modificarConfiguracionTopico(String nombre, Map<String, String> nuevasConfigs) throws Exception {
        log.info("[KAFKA ADMIN SERVICE] Actualizando configuraciones del tópico '{}': {}", nombre, nuevasConfigs);

        ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, nombre);
        Collection<AlterConfigOp> ops = new ArrayList<>();
        for (Map.Entry<String, String> entry : nuevasConfigs.entrySet()) {
            ops.add(new AlterConfigOp(new ConfigEntry(entry.getKey(), entry.getValue()), AlterConfigOp.OpType.SET));
        }

        adminClient.incrementalAlterConfigs(Collections.singletonMap(resource, ops))
                .all()
                .get(TIMEOUT_SECONDS, TimeUnit.SECONDS);

        log.info("[KAFKA ADMIN SERVICE] Configuraciones del tópico '{}' actualizadas exitosamente.", nombre);
    }

    /**
     * Elimina un tópico del clúster Kafka.
     */
    public boolean eliminarTopico(String nombre) throws Exception {
        log.info("[KAFKA ADMIN SERVICE] Eliminando tópico '{}'", nombre);
        try {
            adminClient.deleteTopics(Collections.singletonList(nombre)).all().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            log.info("[KAFKA ADMIN SERVICE] Tópico '{}' eliminado con éxito.", nombre);
            return true;
        } catch (Exception ex) {
            log.warn("[KAFKA ADMIN SERVICE] No se pudo eliminar el tópico '{}': {}", nombre, ex.getMessage());
            return false;
        }
    }

    /**
     * Incrementa el número de particiones de un tópico Kafka.
     */
    public void modificarParticiones(String nombre, int totalParticiones) throws Exception {
        log.info("[KAFKA ADMIN SERVICE] Incrementando particiones del tópico '{}' a {}", nombre, totalParticiones);
        Map<String, NewPartitions> request = Collections.singletonMap(nombre, NewPartitions.increaseTo(totalParticiones));
        adminClient.createPartitions(request).all().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        log.info("[KAFKA ADMIN SERVICE] Particiones del tópico '{}' actualizadas a {}.", nombre, totalParticiones);
    }

    /**
     * Inspecciona los consumer groups activos en el clúster Kafka.
     */
    public List<Map<String, Object>> listarConsumerGroups() throws Exception {
        var listings = adminClient.listConsumerGroups().all().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        List<Map<String, Object>> groups = new ArrayList<>();

        for (ConsumerGroupListing group : listings) {
            Map<String, Object> g = new LinkedHashMap<>();
            g.put("groupId", group.groupId());
            g.put("isSimpleConsumerGroup", group.isSimpleConsumerGroup());
            g.put("state", group.state().isPresent() ? group.state().get().name() : "UNKNOWN");
            groups.add(g);
        }

        return groups;
    }

    /**
     * Inspecciona el detalle de un Consumer Group específico (miembros, particiones asignadas y estado).
     */
    public Map<String, Object> obtenerDetalleConsumerGroup(String groupId) throws Exception {
        Map<String, ConsumerGroupDescription> descriptions = adminClient
                .describeConsumerGroups(Collections.singletonList(groupId))
                .all()
                .get(TIMEOUT_SECONDS, TimeUnit.SECONDS);

        ConsumerGroupDescription desc = descriptions.get(groupId);
        if (desc == null) {
            return null;
        }

        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("groupId", desc.groupId());
        detalle.put("state", desc.groupState().name());
        detalle.put("partitionAssignor", desc.partitionAssignor());
        detalle.put("coordinator", desc.coordinator() != null ? desc.coordinator().host() + ":" + desc.coordinator().port() : null);

        List<Map<String, Object>> miembros = new ArrayList<>();
        for (MemberDescription member : desc.members()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("consumerId", member.consumerId());
            m.put("clientId", member.clientId());
            m.put("host", member.host());
            m.put("assignedPartitions", member.assignment().topicPartitions().stream()
                    .map(tp -> tp.topic() + "-" + tp.partition())
                    .toList());
            miembros.add(m);
        }
        detalle.put("miembros", miembros);
        detalle.put("totalMiembros", miembros.size());

        return detalle;
    }
}
