package com.perfeccity.wallcraft.project.internal.persistence;

import com.perfeccity.wallcraft.project.internal.dimensions.ProjectLayout;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectLayoutRepository extends JpaRepository<ProjectLayout, Long> {

    List<ProjectLayout> findByConfigurationDesignIdOrderByLabel(String configurationDesignId);
}
