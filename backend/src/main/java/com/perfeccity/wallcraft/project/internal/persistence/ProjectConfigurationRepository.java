package com.perfeccity.wallcraft.project.internal.persistence;

import com.perfeccity.wallcraft.project.internal.configuration.ProjectConfiguration;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProjectConfigurationRepository extends JpaRepository<ProjectConfiguration, String> {

    List<ProjectConfiguration> findByCreatedByOrderByUpdatedAtDesc(String createdBy);

    /**
     * Loads the project and takes its row lock ({@code SELECT … FOR UPDATE}) until the transaction ends. Every
     * state-dependent change to a project goes through this, so a state check and the write it guards cannot
     * interleave with another transition on the same project (R-01).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProjectConfiguration p where p.configurationDesignId = :id")
    Optional<ProjectConfiguration> findByIdForUpdate(@Param("id") String id);

    @Query(value = "SELECT nextval('project.configuration_id_seq')", nativeQuery = true)
    long nextConfigurationNumber();
}
