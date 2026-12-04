package com.perfeccity.wallcraft.design.internal.persistence;

import com.perfeccity.wallcraft.design.internal.template.DesignStatus;
import com.perfeccity.wallcraft.design.internal.template.DesignTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DesignTemplateRepository extends JpaRepository<DesignTemplate, String> {

    List<DesignTemplate> findAllByOrderByUpdatedAtDesc();

    List<DesignTemplate> findByStatusOrderByPublishedAtDesc(DesignStatus status);

    @Query(value = "SELECT nextval('design.design_id_seq')", nativeQuery = true)
    long nextDesignNumber();
}
