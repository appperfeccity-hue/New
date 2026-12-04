package com.perfeccity.wallcraft.security.internal.authentication;

import org.springframework.data.jpa.repository.JpaRepository;

interface AppUserRepository extends JpaRepository<AppUser, String> {
}
