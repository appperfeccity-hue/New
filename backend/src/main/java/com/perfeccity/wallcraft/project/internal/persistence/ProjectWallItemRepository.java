package com.perfeccity.wallcraft.project.internal.persistence;

import com.perfeccity.wallcraft.project.internal.placement.ProjectWallItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectWallItemRepository extends JpaRepository<ProjectWallItem, Long> {

    List<ProjectWallItem> findByConfigurationDesignIdOrderById(String configurationDesignId);
}
