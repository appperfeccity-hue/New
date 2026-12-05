package com.perfeccity.wallcraft.project.internal.persistence;

import com.perfeccity.wallcraft.project.internal.actualbom.ActualBomLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ActualBomLineRepository extends JpaRepository<ActualBomLine, Long> {

    List<ActualBomLine> findByConfigurationDesignIdOrderByLineNo(String configurationDesignId);

    // Flush before the delete, but do not clear the persistence context afterwards: clearing detached the design,
    // layout or project loaded earlier in the same request, so its later changes were silently lost (RC-4).
    @Modifying(flushAutomatically = true)
    @Query("delete from ActualBomLine l where l.configurationDesignId = :id")
    void deleteAllForProject(String id);
}
