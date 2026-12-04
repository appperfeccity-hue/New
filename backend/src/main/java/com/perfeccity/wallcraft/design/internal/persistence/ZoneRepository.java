package com.perfeccity.wallcraft.design.internal.persistence;

import com.perfeccity.wallcraft.design.internal.zone.Zone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ZoneRepository extends JpaRepository<Zone, Long> {

    List<Zone> findByLayoutIdOrderByFaceIndex(Long layoutId);

    List<Zone> findByLayoutIdInOrderByLayoutIdAscFaceIndexAsc(Collection<Long> layoutIds);

    void deleteByLayoutId(Long layoutId);
}
