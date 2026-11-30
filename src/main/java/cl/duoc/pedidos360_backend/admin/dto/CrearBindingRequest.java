package cl.duoc.pedidos360_backend.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Collections;
import java.util.Map;

/**
 * DTO de solicitud para la creación y eliminación de bindings en RabbitMQ.
 * Cumple con el requerimiento de la rúbrica:
 * "El microservicio administrador de RabbitMQ debe permitir la creación y eliminación de colas, exchanges y bindings."
 */
public class CrearBindingRequest {

    public enum DestinationType {
        QUEUE,
        EXCHANGE
    }

    @NotBlank(message = "El destino del binding es obligatorio.")
    @Size(min = 1, max = 150, message = "El destino debe tener entre 1 y 150 caracteres.")
    @Pattern(
        regexp = "^[a-zA-Z0-9._-]+$",
        message = "El destino solo puede contener caracteres alfanuméricos, puntos, guiones y guiones bajos."
    )
    private String destination;

    @NotNull(message = "El tipo de destino (QUEUE o EXCHANGE) es obligatorio.")
    private DestinationType destinationType = DestinationType.QUEUE;

    @NotBlank(message = "El exchange de origen es obligatorio.")
    @Size(min = 1, max = 150, message = "El nombre del exchange debe tener entre 1 y 150 caracteres.")
    @Pattern(
        regexp = "^[a-zA-Z0-9._-]+$",
        message = "El exchange solo puede contener caracteres alfanuméricos, puntos, guiones y guiones bajos."
    )
    private String exchange;

    @NotBlank(message = "La routing key es obligatoria.")
    @Size(min = 1, max = 150, message = "La routing key debe tener entre 1 y 150 caracteres.")
    private String routingKey;

    private Map<String, Object> arguments = Collections.emptyMap();

    public CrearBindingRequest() {
    }

    public CrearBindingRequest(String destination, DestinationType destinationType, String exchange, String routingKey) {
        this.destination = destination;
        this.destinationType = destinationType;
        this.exchange = exchange;
        this.routingKey = routingKey;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public DestinationType getDestinationType() {
        return destinationType;
    }

    public void setDestinationType(DestinationType destinationType) {
        this.destinationType = destinationType;
    }

    public String getExchange() {
        return exchange;
    }

    public void setExchange(String exchange) {
        this.exchange = exchange;
    }

    public String getRoutingKey() {
        return routingKey;
    }

    public void setRoutingKey(String routingKey) {
        this.routingKey = routingKey;
    }

    public Map<String, Object> getArguments() {
        return arguments;
    }

    public void setArguments(Map<String, Object> arguments) {
        this.arguments = arguments != null ? arguments : Collections.emptyMap();
    }
}
