package com.perfeccity.wallcraft.product.internal.persistence;

import com.perfeccity.wallcraft.product.internal.profile.ProductProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductProfileRepository extends JpaRepository<ProductProfile, String> {
}
