package cl.duoc.pedidos360_backend.admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * DTO para la modificación de particiones de un tópico Kafka.
 */
public class ModificarParticionesRequest {

    @Min(value = 1, message = "El total de particiones debe ser al menos 1.")
    @Max(value = 100, message = "El total de particiones no puede exceder 100.")
    private int totalParticiones;

    public ModificarParticionesRequest() {
    }

    public ModificarParticionesRequest(int totalParticiones) {
        this.totalParticiones = totalParticiones;
    }

    public int getTotalParticiones() {
        return totalParticiones;
    }

    public void setTotalParticiones(int totalParticiones) {
        this.totalParticiones = totalParticiones;
    }
}
