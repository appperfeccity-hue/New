package com.perfeccity.wallcraft.project.internal.persistence;

import com.perfeccity.wallcraft.project.internal.source.ProjectZone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectZoneRepository extends JpaRepository<ProjectZone, Long> {

    List<ProjectZone> findByConfigurationDesignIdOrderBySourceLayoutIdAscLabelAsc(String configurationDesignId);
}
