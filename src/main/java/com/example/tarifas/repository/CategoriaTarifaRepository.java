package com.example.tarifas.repository;

import com.example.tarifas.model.CategoriaConsumidor;
import com.example.tarifas.model.CategoriaTarifa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoriaTarifaRepository extends JpaRepository<CategoriaTarifa, Long> {

    @Query("select distinct c from CategoriaTarifa c left join fetch c.faixas f " +
           "where c.tabelaTarifaria.id = :tabelaId and c.categoria = :categoria")
    Optional<CategoriaTarifa> findByTabelaIdAndCategoriaWithFaixas(@Param("tabelaId") Long tabelaId,
                                                                   @Param("categoria") CategoriaConsumidor categoria);

    @Query("select distinct c from CategoriaTarifa c left join fetch c.faixas f " +
           "where c.tabelaTarifaria.id = :tabelaId and c.tabelaTarifaria.ativa = true order by c.categoria")
    List<CategoriaTarifa> findAllByTabelaIdWithFaixas(@Param("tabelaId") Long tabelaId);

    @Query("select distinct c from CategoriaTarifa c " +
    	       "join fetch c.tabelaTarifaria t " +
    	       "left join fetch c.faixas f " +
    	       "where t.ativa = true and c.categoria = :categoria " +
    	       "order by t.criadaEm desc, f.inicio asc")
    	List<CategoriaTarifa> findAllAtivasByCategoriaWithFaixas(@Param("categoria") CategoriaConsumidor categoria);
}
