package com.diplomna.warehouse_ai.repository;

import java.util.List;
import java.util.Optional;

import com.diplomna.warehouse_ai.model.AppUser;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

	Optional<AppUser> findByUsername(String username);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<AppUser> findForUpdateByUsername(String username);

	List<AppUser> findAllByOrderByUsernameAsc();

	boolean existsByUsername(String username);

	Optional<AppUser> findByEmail(String email);

	boolean existsByEmailAndUsernameNot(String email, String username);

	boolean existsByEmail(String email);

}
