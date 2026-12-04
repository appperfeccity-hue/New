package com.perfeccity.wallcraft.design.internal.persistence;

import com.perfeccity.wallcraft.design.internal.placement.Placement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PlacementRepository extends JpaRepository<Placement, Long> {

    List<Placement> findByZoneIdInOrderByPlacementId(Collection<Long> zoneIds);

    long countByZoneIdIn(Collection<Long> zoneIds);
}
