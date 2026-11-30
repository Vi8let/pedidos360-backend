package cl.duoc.pedidos360_backend.admin.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.Map;

/**
 * DTO para modificar dinámicamente configuraciones de un tópico Kafka
 * (por ejemplo: retention.ms, cleanup.policy, max.message.bytes).
 */
public class ModificarConfigTopicoRequest {

    @NotEmpty(message = "Debe especificar al menos una configuración (clave -> valor) para actualizar.")
    private Map<String, String> configs;

    public ModificarConfigTopicoRequest() {
    }

    public ModificarConfigTopicoRequest(Map<String, String> configs) {
        this.configs = configs;
    }

    public Map<String, String> getConfigs() {
        return configs;
    }

    public void setConfigs(Map<String, String> configs) {
        this.configs = configs;
    }
}
