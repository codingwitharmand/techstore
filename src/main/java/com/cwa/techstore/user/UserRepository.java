package com.cwa.techstore.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    Optional<AppUser> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    long countByRoleAndEnabledTrue(Role role);

    @Query("""
            select u from AppUser u
            where :pattern is null
               or lower(u.username) like :pattern escape '\\'
               or lower(u.email) like :pattern escape '\\'
               or lower(u.fullName) like :pattern escape '\\'
            """)
    Page<AppUser> search(@Param("pattern") String pattern, Pageable pageable);
}
