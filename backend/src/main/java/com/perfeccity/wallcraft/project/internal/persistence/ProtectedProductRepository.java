package com.perfeccity.wallcraft.project.internal.persistence;

import com.perfeccity.wallcraft.project.internal.tpsassociation.ProtectedProduct;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProtectedProductRepository extends JpaRepository<ProtectedProduct, Long> {

    List<ProtectedProduct> findByConfigurationDesignId(String configurationDesignId);
}
