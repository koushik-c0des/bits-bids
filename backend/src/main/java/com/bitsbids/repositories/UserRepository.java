package com.bitsbids.repositories;

import com.bitsbids.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByBitsEmail(String email);

    boolean existsByBitsEmail(String email);
}
