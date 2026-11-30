package cl.duoc.pedidos360_backend.admin.controller;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.pedidos360_backend.admin.dto.CrearTopicoKafkaRequest;
import cl.duoc.pedidos360_backend.admin.service.KafkaAdminService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class KafkaAdminControllerTest {

    private MockMvc mockMvc;

    @Mock
    private KafkaAdminService kafkaAdminService;

    @InjectMocks
    private KafkaAdminController kafkaAdminController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(kafkaAdminController).build();
    }

    @Test
    void crearTopico_conDatosValidos_retorna201Created() throws Exception {
        String payload = """
                {
                    "nombre": "pedidos.eventos.v2",
                    "particiones": 3,
                    "replicas": 1
                }
                """;

        mockMvc.perform(post("/api/admin/kafka/topics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("SUCCESS")))
                .andExpect(jsonPath("$.topico", is("pedidos.eventos.v2")))
                .andExpect(jsonPath("$.particiones", is(3)));

        verify(kafkaAdminService).crearTopico(any(CrearTopicoKafkaRequest.class));
    }

    @Test
    void listarTopicos_retorna200Ok() throws Exception {
        when(kafkaAdminService.listarTopicos()).thenReturn(List.of("topic1", "topic2"));

        mockMvc.perform(get("/api/admin/kafka/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("SUCCESS")))
                .andExpect(jsonPath("$.total", is(2)));

        verify(kafkaAdminService).listarTopicos();
    }

    @Test
    void obtenerDetalleTopico_cuandoExiste_retorna200Ok() throws Exception {
        when(kafkaAdminService.obtenerDetalleTopico("topic1")).thenReturn(Map.of("nombre", "topic1", "totalParticiones", 3));

        mockMvc.perform(get("/api/admin/kafka/topics/topic1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("SUCCESS")))
                .andExpect(jsonPath("$.detalle.nombre", is("topic1")));

        verify(kafkaAdminService).obtenerDetalleTopico("topic1");
    }

    @Test
    void eliminarTopico_cuandoExiste_retorna200Ok() throws Exception {
        when(kafkaAdminService.eliminarTopico("topic1")).thenReturn(true);

        mockMvc.perform(delete("/api/admin/kafka/topics/topic1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("SUCCESS")));

        verify(kafkaAdminService).eliminarTopico("topic1");
    }

    @Test
    void modificarParticiones_conDatosValidos_retorna200Ok() throws Exception {
        String payload = """
                {
                    "totalParticiones": 6
                }
                """;

        mockMvc.perform(put("/api/admin/kafka/topics/topic1/partitions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("SUCCESS")))
                .andExpect(jsonPath("$.totalParticiones", is(6)));

        verify(kafkaAdminService).modificarParticiones(eq("topic1"), eq(6));
    }

    @Test
    void listarConsumerGroups_retorna200Ok() throws Exception {
        when(kafkaAdminService.listarConsumerGroups()).thenReturn(List.of(Map.of("groupId", "group-1", "state", "STABLE")));

        mockMvc.perform(get("/api/admin/kafka/consumer-groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("SUCCESS")))
                .andExpect(jsonPath("$.total", is(1)));

        verify(kafkaAdminService).listarConsumerGroups();
    }

    @Test
    void modificarConfiguracionTopico_conDatosValidos_retorna200Ok() throws Exception {
        String payload = """
                {
                    "configs": {
                        "retention.ms": "86400000",
                        "cleanup.policy": "delete"
                    }
                }
                """;

        mockMvc.perform(put("/api/admin/kafka/topics/topic1/configs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("SUCCESS")))
                .andExpect(jsonPath("$.topico", is("topic1")))
                .andExpect(jsonPath("$.configs['retention.ms']", is("86400000")));

        verify(kafkaAdminService).modificarConfiguracionTopico(eq("topic1"), eq(Map.of("retention.ms", "86400000", "cleanup.policy", "delete")));
    }

    @Test
    void obtenerDetalleConsumerGroup_cuandoExiste_retorna200Ok() throws Exception {
        when(kafkaAdminService.obtenerDetalleConsumerGroup("pedidos360-analitica-group"))
                .thenReturn(Map.of("groupId", "pedidos360-analitica-group", "state", "STABLE", "totalMiembros", 1));

        mockMvc.perform(get("/api/admin/kafka/consumer-groups/pedidos360-analitica-group"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("SUCCESS")))
                .andExpect(jsonPath("$.detalle.groupId", is("pedidos360-analitica-group")));

        verify(kafkaAdminService).obtenerDetalleConsumerGroup("pedidos360-analitica-group");
    }
}
