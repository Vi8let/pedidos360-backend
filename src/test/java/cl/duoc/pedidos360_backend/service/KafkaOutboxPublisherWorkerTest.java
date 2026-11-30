package cl.duoc.pedidos360_backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.pedidos360_backend.model.OutboxDestino;
import cl.duoc.pedidos360_backend.model.OutboxEvento;
import cl.duoc.pedidos360_backend.repository.OutboxEventoRepository;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;

@ExtendWith(MockitoExtension.class)
class KafkaOutboxPublisherWorkerTest {

    private static final String TOPIC_SEGURIDAD = "pedidos.seguridad.alertas.v1";
    private static final String TOPIC_ORDENES = "pedidos.ordenes.stream.v1";

    @Mock
    private OutboxEventoRepository outboxRepository;

    @Mock
    private KafkaTemplate<Object, Object> kafkaTemplate;

    private KafkaOutboxPublisherWorker worker;

    @BeforeEach
    void setUp() {
        worker = new KafkaOutboxPublisherWorker(outboxRepository, kafkaTemplate, TOPIC_SEGURIDAD, TOPIC_ORDENES);
    }

    @Test
    void procesarEventosPendientes_cuandoNoHayEventos_noPublicaNada() {
        when(outboxRepository.buscarPendientesParaPublicar(eq("PENDIENTE"), eq(OutboxDestino.KAFKA), any(Instant.class), any(Pageable.class)))
                .thenReturn(Collections.emptyList());

        worker.procesarEventosPendientes();

        verify(kafkaTemplate, never()).send(any(String.class), any(String.class), any(String.class));
    }

    @Test
    void publicarEvento_cuandoEsSeguridad_publicaEnTopicSeguridad() {
        OutboxEvento evento = eventoPendiente();
        evento.setAggregateType("SEGURIDAD");
        when(kafkaTemplate.send(TOPIC_SEGURIDAD, evento.getAggregateId(), evento.getPayload()))
                .thenReturn(CompletableFuture.completedFuture(null));

        worker.publicarEvento(evento);

        assertEquals("PUBLICADO", evento.getEstado());
        verify(outboxRepository).save(evento);
    }

    @Test
    void publicarEvento_cuandoEsProducto_publicaEnTopicOrdenes() {
        OutboxEvento evento = eventoPendiente();
        evento.setAggregateType("PRODUCTO");
        when(kafkaTemplate.send(TOPIC_ORDENES, evento.getAggregateId(), evento.getPayload()))
                .thenReturn(CompletableFuture.completedFuture(null));

        worker.publicarEvento(evento);

        assertEquals("PUBLICADO", evento.getEstado());
        verify(kafkaTemplate).send(TOPIC_ORDENES, evento.getAggregateId(), evento.getPayload());
        verify(outboxRepository).save(evento);
    }

    @Test
    void publicarEvento_cuandoFallaBroker_incrementaReintentos() {
        OutboxEvento evento = eventoPendiente();
        evento.setAggregateType("SEGURIDAD");
        when(kafkaTemplate.send(TOPIC_SEGURIDAD, evento.getAggregateId(), evento.getPayload()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker caido")));

        worker.publicarEvento(evento);

        assertEquals("PENDIENTE", evento.getEstado());
        assertEquals(1, evento.getReintentos());
        verify(outboxRepository).save(evento);
    }

    private OutboxEvento eventoPendiente() {
        OutboxEvento evento = new OutboxEvento();
        evento.setId(UUID.randomUUID());
        evento.setAggregateType("SEGURIDAD");
        evento.setAggregateId("usr-123");
        evento.setTipoEvento("ALERTA_ACCESO_DENEGADO");
        evento.setExchange(TOPIC_SEGURIDAD);
        evento.setRoutingKey("rk.seguridad");
        evento.setPayload("{\"eventoId\":\"123\",\"usuarioSub\":\"usr-123\"}");
        evento.setDestino(OutboxDestino.KAFKA);
        evento.setEstado("PENDIENTE");
        evento.setReintentos(0);
        evento.setCreadoEn(Instant.now());
        evento.setProximoIntentoEn(Instant.now());
        return evento;
    }
}
