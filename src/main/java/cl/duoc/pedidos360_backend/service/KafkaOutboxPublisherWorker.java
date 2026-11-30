package cl.duoc.pedidos360_backend.service;

import cl.duoc.pedidos360_backend.config.KafkaNames;
import cl.duoc.pedidos360_backend.model.OutboxDestino;
import cl.duoc.pedidos360_backend.model.OutboxEvento;
import cl.duoc.pedidos360_backend.repository.OutboxEventoRepository;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Worker para el patrón Transactional Outbox hacia Apache Kafka.
 * Cumple con los Indicadores 1, 2 y 4 de la rúbrica Cloud Native:
 * Publica asíncronamente eventos hacia ambos tópicos configurados:
 * - Tópico 1 (Seguridad): pedidos.seguridad.alertas.v1
 * - Tópico 2 (Streaming): pedidos.ordenes.stream.v1
 * Garantiza resiliencia con backoff exponencial y entrega At-Least-Once.
 */
@Component
public class KafkaOutboxPublisherWorker {

    private static final Logger log = LoggerFactory.getLogger(KafkaOutboxPublisherWorker.class);
    private static final int UMBRAL_LOG_ERROR = 5;
    private static final long MAX_ESPERA_REINTENTO_SEGUNDOS = 300;

    private final OutboxEventoRepository outboxRepository;
    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final String securityTopic;
    private final String ordenesTopic;

    public KafkaOutboxPublisherWorker(
            OutboxEventoRepository outboxRepository,
            KafkaTemplate<Object, Object> kafkaTemplate,
            @Value("${app.kafka.security-topic:" + KafkaNames.TOPIC_SEGURIDAD + "}") String securityTopic,
            @Value("${app.kafka.ordenes-topic:" + KafkaNames.TOPIC_ORDENES + "}") String ordenesTopic) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.securityTopic = securityTopic;
        this.ordenesTopic = ordenesTopic;
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void procesarEventosPendientes() {
        List<OutboxEvento> pendientes = outboxRepository.buscarPendientesParaPublicar(
                "PENDIENTE", OutboxDestino.KAFKA, Instant.now(), PageRequest.of(0, 50));

        for (OutboxEvento evento : pendientes) {
            publicarEvento(evento);
        }
    }

    public void publicarEvento(OutboxEvento evento) {
        try {
            // Selección dinámica del tópico según el tipo de agregado
            String topic;
            if ("SEGURIDAD".equalsIgnoreCase(evento.getAggregateType())) {
                topic = securityTopic;
            } else {
                topic = ordenesTopic;
            }

            // Clave por aggregateId: preserva el orden secuencial por entidad/partición
            kafkaTemplate.send(topic, evento.getAggregateId(), evento.getPayload())
                    .get(3, TimeUnit.SECONDS);

            evento.setEstado("PUBLICADO");
            evento.setProcesadoEn(Instant.now());
            evento.setProximoIntentoEn(null);
            evento.setUltimoError(null);
            outboxRepository.save(evento);
            log.info("[KAFKA OUTBOX] Evento [{}] confirmado en topic '{}'. Agregado: {}, Key: {}",
                    evento.getId(), topic, evento.getAggregateType(), evento.getAggregateId());
        } catch (Exception ex) {
            registrarFalla(evento, ex.getMessage());
        }
    }

    private void registrarFalla(OutboxEvento evento, String mensajeError) {
        int nuevosReintentos = evento.getReintentos() + 1;
        evento.setReintentos(nuevosReintentos);
        evento.setUltimoError(mensajeError);

        long esperaSegundos = calcularEsperaReintento(nuevosReintentos);
        evento.setProximoIntentoEn(Instant.now().plusSeconds(esperaSegundos));

        if (nuevosReintentos >= UMBRAL_LOG_ERROR) {
            log.error("[KAFKA OUTBOX] Evento [{}] continúa PENDIENTE tras {} intentos; próximo intento en {} s. Causa: {}",
                    evento.getId(), nuevosReintentos, esperaSegundos, mensajeError);
        } else {
            log.warn("[KAFKA OUTBOX] Falló la publicación del evento [{}] (intento {}). Próximo intento en {} s. Causa: {}",
                    evento.getId(), nuevosReintentos, esperaSegundos, mensajeError);
        }

        outboxRepository.save(evento);
    }

    private long calcularEsperaReintento(int intentos) {
        int exponente = Math.min(Math.max(intentos - 1, 0), 6);
        return Math.min(5L * (1L << exponente), MAX_ESPERA_REINTENTO_SEGUNDOS);
    }
}
