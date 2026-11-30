package cl.duoc.pedidos360_backend.repository;

import cl.duoc.pedidos360_backend.model.OutboxEvento;
import cl.duoc.pedidos360_backend.model.OutboxDestino;
import java.util.List;
import java.util.UUID;
import java.time.Instant;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OutboxEventoRepository extends JpaRepository<OutboxEvento, UUID> {

    /**
     * Recupera los eventos pendientes de publicacion ordenados cronologicamente.
     */
    List<OutboxEvento> findByEstadoOrderByCreadoEnAsc(String estado);

    @Query("""
            select e from OutboxEvento e
            where e.estado = :estado and e.destino = :destino
              and (e.proximoIntentoEn is null or e.proximoIntentoEn <= :ahora)
            order by e.creadoEn asc
            """)
    List<OutboxEvento> buscarPendientesParaPublicar(
            @Param("estado") String estado,
            @Param("destino") OutboxDestino destino,
            @Param("ahora") Instant ahora,
            Pageable pageable);
}

