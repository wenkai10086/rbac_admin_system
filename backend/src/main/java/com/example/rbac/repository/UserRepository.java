package com.example.rbac.repository;

import com.example.rbac.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsernameAndIdNot(String username, Long id);

    boolean existsByEmailAndIdNot(String email, Long id);

    long countByRoles_Id(Long roleId);

    @Query("select count(distinct u) from User u join u.roles r where r.code = :code")
    long countByRoleCode(@Param("code") String code);

    /**
     * 每次请求认证时按用户 ID 实时读取角色与权限，保证管理员改动权限后立即生效。
     */
    @Query("select distinct u from User u left join fetch u.roles r left join fetch r.permissions where u.id = :id")
    Optional<User> findWithRolesAndPermissionsById(@Param("id") Long id);
}
