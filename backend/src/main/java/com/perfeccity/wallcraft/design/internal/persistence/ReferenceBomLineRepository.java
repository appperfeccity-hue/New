package com.perfeccity.wallcraft.design.internal.persistence;

import com.perfeccity.wallcraft.design.internal.referencebom.ReferenceBomLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReferenceBomLineRepository extends JpaRepository<ReferenceBomLine, Long> {

    List<ReferenceBomLine> findByDesignIdOrderByLineNo(String designId);

    long countByLayoutId(Long layoutId);

    // Flush before the delete, but do not clear the persistence context afterwards: clearing detached the design,
    // layout or project loaded earlier in the same request, so its later changes were silently lost (RC-4).
    @Modifying(flushAutomatically = true)
    @Query("delete from ReferenceBomLine l where l.designId = :designId")
    void deleteAllForDesign(String designId);

    // Flush before the delete, but do not clear the persistence context afterwards: clearing detached the design,
    // layout or project loaded earlier in the same request, so its later changes were silently lost (RC-4).
    @Modifying(flushAutomatically = true)
    @Query("delete from ReferenceBomLine l where l.layoutId = :layoutId")
    void deleteAllForLayout(Long layoutId);
}
