package com.perfeccity.wallcraft.project.internal.persistence;

import com.perfeccity.wallcraft.project.internal.tpsassociation.ProjectTpsDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectTpsDocumentRepository extends JpaRepository<ProjectTpsDocument, String> {

    List<ProjectTpsDocument> findByConfigurationDesignIdOrderByRequestedAtDesc(String configurationDesignId);
}
