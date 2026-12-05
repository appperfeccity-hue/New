package com.perfeccity.wallcraft.design.internal.persistence;

import com.perfeccity.wallcraft.design.internal.template.DesignStatus;
import com.perfeccity.wallcraft.design.internal.template.DesignTemplate;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DesignTemplateRepository extends JpaRepository<DesignTemplate, String> {

    List<DesignTemplate> findAllByOrderByUpdatedAtDesc();

    List<DesignTemplate> findByStatusOrderByPublishedAtDesc(DesignStatus status);

    /**
     * Loads the design and takes its row lock ({@code SELECT … FOR UPDATE}) until the transaction ends. Every
     * change to a design and every lifecycle transition (publish, unpublish, delete) goes through this, so that
     * the editability check, publication validation and the write they guard are serialized per design (DP-1).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DesignTemplate d where d.designId = :designId")
    Optional<DesignTemplate> findByIdForUpdate(@Param("designId") String designId);

    @Query(value = "SELECT nextval('design.design_id_seq')", nativeQuery = true)
    long nextDesignNumber();
}
