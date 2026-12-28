package com.perfeccity.wallcraft.design.internal.persistence;

import com.perfeccity.wallcraft.design.internal.wallitem.WallItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface WallItemRepository extends JpaRepository<WallItem, Long> {

    List<WallItem> findByLayoutIdInOrderByWallItemId(Collection<Long> layoutIds);
}
