package com.perfeccity.wallcraft.project.internal.persistence;

import com.perfeccity.wallcraft.project.internal.placement.ProjectColour;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectColourRepository extends JpaRepository<ProjectColour, Long> {

    List<ProjectColour> findByConfigurationDesignId(String configurationDesignId);
}
