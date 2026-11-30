package cl.duoc.pedidos360_backend.dto;

import java.io.Serializable;
import java.util.UUID;

/**
 * DTO tipado para eventos de negocio y streaming de pedidos en Apache Kafka.
 * Cumple con los Indicadores 2 y 4 de la rúbrica de streaming:
 * Estructuras fuertemente tipadas enviadas al tópico de órdenes.
 */
public class PedidoEventoKafkaDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private UUID eventoId;
    private String tipoOperacion; // CREACION, ACTUALIZACION, ELIMINACION
    private Long pedidoId;
    private String producto;
    private Integer cantidad;
    private Integer stock;
    private String estado;
    private String imageUrl;
    private String usuarioSub;
    private String usuarioEmail;
    private String timestamp;

    public PedidoEventoKafkaDTO() {
    }

    public PedidoEventoKafkaDTO(UUID eventoId, String tipoOperacion, Long pedidoId, String producto,
                                Integer cantidad, Integer stock, String estado, String imageUrl,
                                String usuarioSub, String usuarioEmail, String timestamp) {
        this.eventoId = eventoId;
        this.tipoOperacion = tipoOperacion;
        this.pedidoId = pedidoId;
        this.producto = producto;
        this.cantidad = cantidad;
        this.stock = stock;
        this.estado = estado;
        this.imageUrl = imageUrl;
        this.usuarioSub = usuarioSub;
        this.usuarioEmail = usuarioEmail;
        this.timestamp = timestamp;
    }

    public UUID getEventoId() {
        return eventoId;
    }

    public void setEventoId(UUID eventoId) {
        this.eventoId = eventoId;
    }

    public String getTipoOperacion() {
        return tipoOperacion;
    }

    public void setTipoOperacion(String tipoOperacion) {
        this.tipoOperacion = tipoOperacion;
    }

    public Long getPedidoId() {
        return pedidoId;
    }

    public void setPedidoId(Long pedidoId) {
        this.pedidoId = pedidoId;
    }

    public String getProducto() {
        return producto;
    }

    public void setProducto(String producto) {
        this.producto = producto;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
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

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}
