package com.perfeccity.wallcraft.design.internal.persistence;

import com.perfeccity.wallcraft.design.internal.layout.Layout;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LayoutRepository extends JpaRepository<Layout, Long> {

    List<Layout> findByDesignIdOrderByPosition(String designId);
}
