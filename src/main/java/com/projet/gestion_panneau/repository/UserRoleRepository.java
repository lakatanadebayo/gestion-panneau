package com.projet.gestion_panneau.repository;

import com.projet.gestion_panneau.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {
    Optional<UserRole> findByUser_IdAndRole_Id(UUID userId, UUID roleId);
    @Query("""
                SELECT u
                FROM UserRole u
                WHERE u.user.id = :id
            """)
    List<UserRole> findUserRoleByUserId(UUID id);
}
