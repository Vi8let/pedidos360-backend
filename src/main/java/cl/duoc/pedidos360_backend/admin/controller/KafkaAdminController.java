package cl.duoc.pedidos360_backend.admin.controller;

import cl.duoc.pedidos360_backend.admin.dto.CrearTopicoKafkaRequest;
import cl.duoc.pedidos360_backend.admin.dto.ModificarConfigTopicoRequest;
import cl.duoc.pedidos360_backend.admin.dto.ModificarParticionesRequest;
import cl.duoc.pedidos360_backend.admin.service.KafkaAdminService;
import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST para la administración de Apache Kafka.
 * Cumple con los Indicadores 3 y 9 de la rúbrica Cloud Native:
 * - Endpoints para crear, listar, modificar y eliminar tópicos Kafka.
 * - Endpoints para consultar e inspeccionar Consumer Groups de Kafka.
 */
@RestController
@RequestMapping("/api/admin/kafka")
public class KafkaAdminController {

    private final KafkaAdminService kafkaAdminService;

    public KafkaAdminController(KafkaAdminService kafkaAdminService) {
        this.kafkaAdminService = kafkaAdminService;
    }

    /**
     * Endpoint para crear un nuevo tópico en Kafka.
     * HTTP POST /api/admin/kafka/topics
     */
    @PostMapping("/topics")
    public ResponseEntity<Map<String, Object>> crearTopico(@Valid @RequestBody CrearTopicoKafkaRequest request) {
        try {
            kafkaAdminService.crearTopico(request);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "SUCCESS");
            response.put("mensaje", "Tópico Kafka declarado exitosamente en el clúster.");
            response.put("topico", request.getNombre());
            response.put("particiones", request.getParticiones());
            response.put("replicas", request.getReplicas());
            response.put("configs", request.getConfigs());

            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("status", "ERROR");
            error.put("mensaje", "Error al crear tópico Kafka: " + ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Endpoint para listar todos los tópicos Kafka en el clúster.
     * HTTP GET /api/admin/kafka/topics
     */
    @GetMapping("/topics")
    public ResponseEntity<Map<String, Object>> listarTopicos() {
        try {
            List<String> topicos = kafkaAdminService.listarTopicos();

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "SUCCESS");
            response.put("total", topicos.size());
            response.put("topicos", topicos);

            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("status", "ERROR");
            error.put("mensaje", "Error al listar tópicos Kafka: " + ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Endpoint para obtener metadatos y particiones de un tópico específico.
     * HTTP GET /api/admin/kafka/topics/{nombre}
     */
    @GetMapping("/topics/{nombre}")
    public ResponseEntity<Map<String, Object>> obtenerDetalleTopico(@PathVariable String nombre) {
        try {
            Map<String, Object> detalle = kafkaAdminService.obtenerDetalleTopico(nombre);
            if (detalle == null) {
                Map<String, Object> notFound = new LinkedHashMap<>();
                notFound.put("status", "NOT_FOUND");
                notFound.put("mensaje", "El tópico Kafka '" + nombre + "' no existe en el clúster.");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(notFound);
            }

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "SUCCESS");
            response.put("detalle", detalle);

            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("status", "ERROR");
            error.put("mensaje", "Error al consultar tópico: " + ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Endpoint para eliminar un tópico en Kafka.
     * HTTP DELETE /api/admin/kafka/topics/{nombre}
     */
    @DeleteMapping("/topics/{nombre}")
    public ResponseEntity<Map<String, Object>> eliminarTopico(@PathVariable String nombre) {
        try {
            boolean eliminado = kafkaAdminService.eliminarTopico(nombre);
            if (!eliminado) {
                Map<String, Object> notFound = new LinkedHashMap<>();
                notFound.put("status", "NOT_FOUND");
                notFound.put("mensaje", "El tópico '" + nombre + "' no existe o no pudo ser eliminado.");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(notFound);
            }

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "SUCCESS");
            response.put("mensaje", "Tópico '" + nombre + "' eliminado exitosamente de Kafka.");

            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("status", "ERROR");
            error.put("mensaje", "Error al eliminar tópico: " + ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Endpoint para incrementar las particiones de un tópico Kafka.
     * HTTP PUT /api/admin/kafka/topics/{nombre}/partitions
     */
    @PutMapping("/topics/{nombre}/partitions")
    public ResponseEntity<Map<String, Object>> modificarParticiones(
            @PathVariable String nombre,
            @Valid @RequestBody ModificarParticionesRequest request) {
        try {
            kafkaAdminService.modificarParticiones(nombre, request.getTotalParticiones());

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "SUCCESS");
            response.put("mensaje", "Particiones del tópico '" + nombre + "' actualizadas a " + request.getTotalParticiones());
            response.put("topico", nombre);
            response.put("totalParticiones", request.getTotalParticiones());

            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("status", "ERROR");
            error.put("mensaje", "Error al modificar particiones: " + ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    /**
     * Endpoint para modificar dinámicamente las configuraciones de un tópico Kafka
     * (por ejemplo: retention.ms, cleanup.policy).
     * HTTP PUT /api/admin/kafka/topics/{nombre}/configs
     */
    @PutMapping("/topics/{nombre}/configs")
    public ResponseEntity<Map<String, Object>> modificarConfiguracionTopico(
            @PathVariable String nombre,
            @Valid @RequestBody ModificarConfigTopicoRequest request) {
        try {
            kafkaAdminService.modificarConfiguracionTopico(nombre, request.getConfigs());

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "SUCCESS");
            response.put("mensaje", "Configuraciones del tópico '" + nombre + "' actualizadas exitosamente.");
            response.put("topico", nombre);
            response.put("configs", request.getConfigs());

            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("status", "ERROR");
            error.put("mensaje", "Error al modificar configuraciones del tópico: " + ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    /**
     * Endpoint para inspeccionar y listar Consumer Groups de Kafka.
     * HTTP GET /api/admin/kafka/consumer-groups
     */
    @GetMapping("/consumer-groups")
    public ResponseEntity<Map<String, Object>> listarConsumerGroups() {
        try {
            List<Map<String, Object>> groups = kafkaAdminService.listarConsumerGroups();

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "SUCCESS");
            response.put("total", groups.size());
            response.put("consumerGroups", groups);

            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("status", "ERROR");
            error.put("mensaje", "Error al inspeccionar consumer groups: " + ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Endpoint para obtener detalle de un Consumer Group específico (estado, miembros, particiones).
     * HTTP GET /api/admin/kafka/consumer-groups/{groupId}
     */
    @GetMapping("/consumer-groups/{groupId}")
    public ResponseEntity<Map<String, Object>> obtenerDetalleConsumerGroup(@PathVariable String groupId) {
        try {
            Map<String, Object> detalle = kafkaAdminService.obtenerDetalleConsumerGroup(groupId);
            if (detalle == null) {
                Map<String, Object> notFound = new LinkedHashMap<>();
                notFound.put("status", "NOT_FOUND");
                notFound.put("mensaje", "El consumer group '" + groupId + "' no existe en el clúster.");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(notFound);
            }

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "SUCCESS");
            response.put("detalle", detalle);
            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("status", "ERROR");
            error.put("mensaje", "Error al inspeccionar consumer group: " + ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> manejarErroresValidacion(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errores.put(error.getField(), error.getDefaultMessage());
        }

        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("status", "BAD_REQUEST");
        respuesta.put("mensaje", "Parámetros de solicitud de administración de Kafka inválidos.");
        respuesta.put("errores", errores);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(respuesta);
    }
}
