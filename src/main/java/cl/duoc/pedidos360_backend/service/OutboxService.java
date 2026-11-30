package cl.duoc.pedidos360_backend.service;

import cl.duoc.pedidos360_backend.config.RabbitNames;
import cl.duoc.pedidos360_backend.config.KafkaNames;
import cl.duoc.pedidos360_backend.dto.AlertaSeguridadKafkaDTO;
import cl.duoc.pedidos360_backend.dto.AuditoriaEventoDTO;
import cl.duoc.pedidos360_backend.dto.PedidoEventoKafkaDTO;
import cl.duoc.pedidos360_backend.model.OutboxEvento;
import cl.duoc.pedidos360_backend.model.OutboxDestino;
import cl.duoc.pedidos360_backend.model.Pedido;
import cl.duoc.pedidos360_backend.repository.OutboxEventoRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio encargado de gestionar el patrón Transactional Outbox.
 * Registra los eventos de auditoría dentro de la misma transacción ACID
 * de la operación de inventario, garantizando entrega At-Least-Once tanto
 * hacia RabbitMQ (colas de auditoría) como hacia Apache Kafka (streaming y alertas).
 */
@Service
public class OutboxService {

    private static final Logger log = LoggerFactory.getLogger(OutboxService.class);

    private final OutboxEventoRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public OutboxService(OutboxEventoRepository outboxRepository, ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Registra un evento de inventario (creación o modificación) en la tabla Outbox
     * tanto para RabbitMQ como para el streaming de órdenes en Kafka.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarEventoInventario(Pedido pedido, String accion, String routingKey) {
        UUID eventoIdRabbit = UUID.randomUUID();
        UUID eventoIdKafka = UUID.randomUUID();
        String usuarioSub = obtenerUsuarioSubActual();
        String usuarioEmail = obtenerUsuarioEmailActual();
        String now = Instant.now().toString();

        // 1. Destino RabbitMQ (Auditoría de inventario tradicional)
        AuditoriaEventoDTO rabbitDto = new AuditoriaEventoDTO(
                eventoIdRabbit,
                routingKey,
                accion,
                pedido.getId(),
                pedido.getProducto(),
                pedido.getCantidad(),
                pedido.getStock(),
                pedido.getEstado(),
                pedido.getImageUrl(),
                usuarioSub,
                usuarioEmail,
                now
        );
        guardarEnOutbox(
                eventoIdRabbit,
                "PRODUCTO",
                String.valueOf(pedido.getId()),
                routingKey,
                RabbitNames.TOPIC_EXCHANGE,
                routingKey,
                rabbitDto,
                OutboxDestino.RABBIT
        );

        // 2. Destino Apache Kafka (Streaming de órdenes en tiempo real - Indicadores 1, 2, 4)
        PedidoEventoKafkaDTO kafkaDto = new PedidoEventoKafkaDTO(
                eventoIdKafka,
                accion,
                pedido.getId(),
                pedido.getProducto(),
                pedido.getCantidad(),
                pedido.getStock(),
                pedido.getEstado(),
                pedido.getImageUrl(),
                usuarioSub,
                usuarioEmail,
                now
        );
        guardarEnOutbox(
                eventoIdKafka,
                "PRODUCTO",
                String.valueOf(pedido.getId()),
                accion,
                KafkaNames.TOPIC_ORDENES,
                routingKey,
                kafkaDto,
                OutboxDestino.KAFKA
        );
    }

    /**
     * Registra el evento de baja/eliminación en Outbox para RabbitMQ y Kafka.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarEventoEliminacion(Pedido pedidoSnapshot) {
        UUID eventoIdRabbit = UUID.randomUUID();
        UUID eventoIdKafka = UUID.randomUUID();
        String usuarioSub = obtenerUsuarioSubActual();
        String usuarioEmail = obtenerUsuarioEmailActual();
        String now = Instant.now().toString();

        // 1. Destino RabbitMQ
        AuditoriaEventoDTO rabbitDto = new AuditoriaEventoDTO(
                eventoIdRabbit,
                RabbitNames.RK_PRODUCTO_ELIMINADO,
                "ELIMINACION",
                pedidoSnapshot.getId(),
                pedidoSnapshot.getProducto(),
                pedidoSnapshot.getCantidad(),
                pedidoSnapshot.getStock(),
                pedidoSnapshot.getEstado(),
                pedidoSnapshot.getImageUrl(),
                usuarioSub,
                usuarioEmail,
                now
        );
        guardarEnOutbox(
                eventoIdRabbit,
                "PRODUCTO",
                String.valueOf(pedidoSnapshot.getId()),
                RabbitNames.RK_PRODUCTO_ELIMINADO,
                RabbitNames.TOPIC_EXCHANGE,
                RabbitNames.RK_PRODUCTO_ELIMINADO,
                rabbitDto,
                OutboxDestino.RABBIT
        );

        // 2. Destino Apache Kafka (Streaming de bajas / eliminaciones)
        PedidoEventoKafkaDTO kafkaDto = new PedidoEventoKafkaDTO(
                eventoIdKafka,
                "ELIMINACION",
                pedidoSnapshot.getId(),
                pedidoSnapshot.getProducto(),
                pedidoSnapshot.getCantidad(),
                pedidoSnapshot.getStock(),
                pedidoSnapshot.getEstado(),
                pedidoSnapshot.getImageUrl(),
                usuarioSub,
                usuarioEmail,
                now
        );
        guardarEnOutbox(
                eventoIdKafka,
                "PRODUCTO",
                String.valueOf(pedidoSnapshot.getId()),
                "ELIMINACION",
                KafkaNames.TOPIC_ORDENES,
                RabbitNames.RK_PRODUCTO_ELIMINADO,
                kafkaDto,
                OutboxDestino.KAFKA
        );
    }

    /**
     * Registra alertas 403 en Kafka (tópico de seguridad), independiente de la transacción HTTP.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarAlertaSeguridad(String usuarioSub, String usuarioEmail, String ruta, String metodo, String motivo) {
        UUID eventoId = UUID.randomUUID();
        String now = Instant.now().toString();

        AlertaSeguridadKafkaDTO alertaDto = new AlertaSeguridadKafkaDTO(
                eventoId,
                "ALERTA_ACCESO_DENEGADO",
                usuarioSub != null ? usuarioSub : "ANONYMOUS",
                usuarioEmail,
                ruta,
                metodo,
                motivo,
                now
        );

        guardarEnOutbox(
                eventoId,
                "SEGURIDAD",
                usuarioSub != null ? usuarioSub : "ANONYMOUS",
                "ALERTA_ACCESO_DENEGADO",
                KafkaNames.TOPIC_SEGURIDAD,
                RabbitNames.RK_SEGURIDAD,
                alertaDto,
                OutboxDestino.KAFKA
        );
    }

    private void guardarEnOutbox(UUID eventoId, String aggregateType, String aggregateId, String tipoEvento,
                                 String exchange, String routingKey, Object dto,
                                 OutboxDestino destino) {
        try {
            String jsonPayload = objectMapper.writeValueAsString(dto);
            OutboxEvento outboxEvento = new OutboxEvento(
                    aggregateType,
                    aggregateId,
                    tipoEvento,
                    exchange,
                    routingKey,
                    jsonPayload
            );
            outboxEvento.setId(eventoId);
            outboxEvento.setDestino(destino);
            outboxRepository.save(outboxEvento);
            log.info("[OUTBOX] Evento '{}' registrado para destino '{}' con ID: {}", tipoEvento, destino, eventoId);
        } catch (JsonProcessingException e) {
            log.error("[OUTBOX] Error al serializar payload de auditoría a JSON: {}", e.getMessage(), e);
            throw new RuntimeException("Error al serializar evento outbox", e);
        }
    }

    private String obtenerUsuarioSubActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        } else if (auth != null && auth.getName() != null) {
            return auth.getName();
        }
        return "SISTEMA";
    }

    private String obtenerUsuarioEmailActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt && jwt.hasClaim("email")) {
            return jwt.getClaimAsString("email");
        }
        return null;
    }
}
