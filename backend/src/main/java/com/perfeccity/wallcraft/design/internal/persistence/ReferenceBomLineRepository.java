package com.perfeccity.wallcraft.design.internal.persistence;

import com.perfeccity.wallcraft.design.internal.referencebom.ReferenceBomLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReferenceBomLineRepository extends JpaRepository<ReferenceBomLine, Long> {

    List<ReferenceBomLine> findByDesignIdOrderByLineNo(String designId);

    long countByLayoutId(Long layoutId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ReferenceBomLine l where l.designId = :designId")
    void deleteAllForDesign(String designId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ReferenceBomLine l where l.layoutId = :layoutId")
    void deleteAllForLayout(Long layoutId);
}
