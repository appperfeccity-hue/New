package com.perfeccity.wallcraft.project.internal.persistence;

import com.perfeccity.wallcraft.project.internal.configuration.ProjectConfiguration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProjectConfigurationRepository extends JpaRepository<ProjectConfiguration, String> {

    List<ProjectConfiguration> findAllByOrderByUpdatedAtDesc();

    @Query(value = "SELECT nextval('project.configuration_id_seq')", nativeQuery = true)
    long nextConfigurationNumber();
}
