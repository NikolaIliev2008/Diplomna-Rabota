package com.diplomna.warehouse_ai.repository;

import java.util.Optional;

import com.diplomna.warehouse_ai.model.AppUser;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

	Optional<AppUser> findByUsername(String username);

}
