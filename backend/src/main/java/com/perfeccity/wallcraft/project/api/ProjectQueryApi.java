package com.perfeccity.wallcraft.project.api;

import java.util.List;
import java.util.Optional;

/** Read-only Project Truth API. */
public interface ProjectQueryApi {

    List<ProjectReference> listProjects();

    Optional<ProjectReference> getProject(String configurationDesignId);
}
