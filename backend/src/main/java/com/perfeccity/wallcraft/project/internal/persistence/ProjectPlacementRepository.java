package com.perfeccity.wallcraft.project.internal.persistence;

import com.perfeccity.wallcraft.project.internal.placement.ProjectPlacement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectPlacementRepository extends JpaRepository<ProjectPlacement, Long> {

    List<ProjectPlacement> findByConfigurationDesignIdOrderById(String configurationDesignId);
}
