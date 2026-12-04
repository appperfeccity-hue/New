package com.perfeccity.wallcraft.project.internal.persistence;

import com.perfeccity.wallcraft.project.internal.adaptations.SiteAdaptation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SiteAdaptationRepository extends JpaRepository<SiteAdaptation, Long> {

    List<SiteAdaptation> findByConfigurationDesignIdOrderById(String configurationDesignId);
}
