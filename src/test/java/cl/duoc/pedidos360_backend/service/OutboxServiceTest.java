package cl.duoc.pedidos360_backend.service;

import cl.duoc.pedidos360_backend.config.KafkaNames;
import cl.duoc.pedidos360_backend.config.RabbitNames;
import cl.duoc.pedidos360_backend.model.OutboxEvento;
import cl.duoc.pedidos360_backend.model.OutboxDestino;
import cl.duoc.pedidos360_backend.model.Pedido;
import cl.duoc.pedidos360_backend.repository.OutboxEventoRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxServiceTest {

    @Mock
    private OutboxEventoRepository outboxRepository;

    private ObjectMapper objectMapper;
    private OutboxService outboxService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        outboxService = new OutboxService(outboxRepository, objectMapper);
    }

    @Test
    void testRegistrarEventoInventarioGuardaEnOutboxTantoParaRabbitComoParaKafka() {
        Pedido pedido = new Pedido(10L, "Notebook Gamer", "https://img.com/nb.jpg", 1, 20, "DISPONIBLE");

        outboxService.registrarEventoInventario(pedido, "CREACION", RabbitNames.RK_PRODUCTO_CREADO);

        ArgumentCaptor<OutboxEvento> captor = ArgumentCaptor.forClass(OutboxEvento.class);
        verify(outboxRepository, times(2)).save(captor.capture());

        List<OutboxEvento> eventos = captor.getAllValues();
        assertEquals(2, eventos.size());

        OutboxEvento rabbit = eventos.stream().filter(e -> e.getDestino() == OutboxDestino.RABBIT).findFirst().orElseThrow();
        assertNotNull(rabbit.getId());
        assertEquals("PRODUCTO", rabbit.getAggregateType());
        assertEquals("10", rabbit.getAggregateId());
        assertEquals(RabbitNames.RK_PRODUCTO_CREADO, rabbit.getRoutingKey());
        assertEquals(RabbitNames.TOPIC_EXCHANGE, rabbit.getExchange());
        assertEquals("PENDIENTE", rabbit.getEstado());
        assertTrue(rabbit.getPayload().contains("Notebook Gamer"));

        OutboxEvento kafka = eventos.stream().filter(e -> e.getDestino() == OutboxDestino.KAFKA).findFirst().orElseThrow();
        assertNotNull(kafka.getId());
        assertEquals("PRODUCTO", kafka.getAggregateType());
        assertEquals(KafkaNames.TOPIC_ORDENES, kafka.getExchange());
        assertTrue(kafka.getPayload().contains("Notebook Gamer"));
    }

    @Test
    void testRegistrarEventoEliminacionPreservaSnapshotEnOutbox() {
        Pedido pedido = new Pedido(25L, "GPU RTX 4090", "https://img.com/gpu.jpg", 2, 5, "EN_PREPARACION");

        outboxService.registrarEventoEliminacion(pedido);

        ArgumentCaptor<OutboxEvento> captor = ArgumentCaptor.forClass(OutboxEvento.class);
        verify(outboxRepository, times(2)).save(captor.capture());

        List<OutboxEvento> eventos = captor.getAllValues();
        OutboxEvento rabbit = eventos.stream().filter(e -> e.getDestino() == OutboxDestino.RABBIT).findFirst().orElseThrow();
        assertEquals("25", rabbit.getAggregateId());
        assertEquals(RabbitNames.RK_PRODUCTO_ELIMINADO, rabbit.getRoutingKey());
        assertTrue(rabbit.getPayload().contains("GPU RTX 4090"));

        OutboxEvento kafka = eventos.stream().filter(e -> e.getDestino() == OutboxDestino.KAFKA).findFirst().orElseThrow();
        assertEquals(KafkaNames.TOPIC_ORDENES, kafka.getExchange());
        assertTrue(kafka.getPayload().contains("GPU RTX 4090"));
    }

    @Test
    void testRegistrarAlertaSeguridadDirigeEventoAKafka() {
        outboxService.registrarAlertaSeguridad(
                "usuario-1", "usuario@example.com", "/api/pedidos", "POST", "Acceso denegado");

        ArgumentCaptor<OutboxEvento> captor = ArgumentCaptor.forClass(OutboxEvento.class);
        verify(outboxRepository).save(captor.capture());

        OutboxEvento kafka = captor.getValue();
        assertEquals("SEGURIDAD", kafka.getAggregateType());
        assertTrue(kafka.getPayload().contains("ALERTA_ACCESO_DENEGADO"));
        assertEquals(OutboxDestino.KAFKA, kafka.getDestino());
    }
}
