package com.booking.rooms.domain;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppUserRepository extends JpaRepository<AppUser, Long>{
	
	@Query("SELECT r FROM AppUser r WHERE r.username = :username")
	Optional<AppUser> findByUsername(@Param("username") String username);
	
}
