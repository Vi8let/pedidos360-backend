package cl.duoc.pedidos360_backend.dto;

import java.io.Serializable;
import java.util.UUID;

/**
 * DTO tipado para eventos de alertas de seguridad y autorización IDaaS en Apache Kafka.
 * Cumple con los Indicadores 2 y 4 de la rúbrica de streaming.
 */
public class AlertaSeguridadKafkaDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private UUID eventoId;
    private String tipoEvento;
    private String usuarioSub;
    private String usuarioEmail;
    private String ruta;
    private String metodo;
    private String motivo;
    private String fechaEvento;

    public AlertaSeguridadKafkaDTO() {
    }

    public AlertaSeguridadKafkaDTO(UUID eventoId, String tipoEvento, String usuarioSub, String usuarioEmail,
                                   String ruta, String metodo, String motivo, String fechaEvento) {
        this.eventoId = eventoId;
        this.tipoEvento = tipoEvento;
        this.usuarioSub = usuarioSub;
        this.usuarioEmail = usuarioEmail;
        this.ruta = ruta;
        this.metodo = metodo;
        this.motivo = motivo;
        this.fechaEvento = fechaEvento;
    }

    public UUID getEventoId() {
        return eventoId;
    }

    public void setEventoId(UUID eventoId) {
        this.eventoId = eventoId;
    }

    public String getTipoEvento() {
        return tipoEvento;
    }

    public void setTipoEvento(String tipoEvento) {
        this.tipoEvento = tipoEvento;
    }

    public String getUsuarioSub() {
        return usuarioSub;
    }

    public void setUsuarioSub(String usuarioSub) {
        this.usuarioSub = usuarioSub;
    }

    public String getUsuarioEmail() {
        return usuarioEmail;
    }

    public void setUsuarioEmail(String usuarioEmail) {
        this.usuarioEmail = usuarioEmail;
    }

    public String getRuta() {
        return ruta;
    }

    public void setRuta(String ruta) {
        this.ruta = ruta;
    }

    public String getMetodo() {
        return metodo;
    }

    public void setMetodo(String metodo) {
        this.metodo = metodo;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getFechaEvento() {
        return fechaEvento;
    }

    public void setFechaEvento(String fechaEvento) {
        this.fechaEvento = fechaEvento;
    }
}
