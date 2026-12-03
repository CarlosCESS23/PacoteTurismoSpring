package com.example.pacoteturismospring.repository;

import com.example.pacoteturismospring.model.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ItemRepository extends JpaRepository<Item, Long> {

    @Modifying
    @Query(value = """
            delete from itens
            where id in (:ids)
              and not exists (select 1 from pacote_item where item_id = itens.id)
            """, nativeQuery = true)
    void excluirSemPacote(@Param("ids") List<Long> ids);
}
