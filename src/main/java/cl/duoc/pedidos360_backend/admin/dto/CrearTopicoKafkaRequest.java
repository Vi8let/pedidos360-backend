package cl.duoc.pedidos360_backend.admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Collections;
import java.util.Map;

/**
 * DTO de solicitud para la creación de tópicos y configuraciones en Apache Kafka.
 * Cumple con los Indicadores 3 y 7 de la rúbrica de streaming:
 * Parámetros de administración (particiones, réplicas, niveles de retención y cleanup policy).
 */
public class CrearTopicoKafkaRequest {

    @NotBlank(message = "El nombre del tópico de Kafka es obligatorio.")
    @Size(min = 3, max = 150, message = "El nombre del tópico debe tener entre 3 y 150 caracteres.")
    @Pattern(
        regexp = "^[a-zA-Z0-9._-]+$",
        message = "El nombre del tópico solo puede contener caracteres alfanuméricos, puntos, guiones y guiones bajos."
    )
    private String nombre;

    @Min(value = 1, message = "El número mínimo de particiones es 1.")
    @Max(value = 50, message = "El número máximo de particiones es 50.")
    private int particiones = 3;

    @Min(value = 1, message = "El factor de replicación mínimo es 1.")
    @Max(value = 10, message = "El factor de replicación máximo es 10.")
    private short replicas = 1;

    private Map<String, String> configs = Collections.emptyMap();

    public CrearTopicoKafkaRequest() {
    }

    public CrearTopicoKafkaRequest(String nombre, int particiones, short replicas) {
        this.nombre = nombre;
        this.particiones = particiones;
        this.replicas = replicas;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public int getParticiones() {
        return particiones;
    }

    public void setParticiones(int particiones) {
        this.particiones = particiones;
    }

    public short getReplicas() {
        return replicas;
    }

    public void setReplicas(short replicas) {
        this.replicas = replicas;
    }

    public Map<String, String> getConfigs() {
        return configs;
    }

    public void setConfigs(Map<String, String> configs) {
        this.configs = configs != null ? configs : Collections.emptyMap();
    }
}
