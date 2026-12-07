package com.projet.gestion_panneau.repository;

import com.projet.gestion_panneau.entity.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, UUID> {
    Optional<RolePermission> findByRoleIdAndPermissionId(UUID roleId, UUID permissionId);
    @Query("""
                SELECT r
                FROM RolePermission r
                WHERE r.role.id = :id
            """)
    List<RolePermission> findRolePermissionByRoleId(UUID id);

    List<RolePermission> findRolePermissionByRoleIdIn(Collection<UUID> roleIds);
}
