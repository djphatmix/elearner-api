package ls.co.elearner.profile.repository;

import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProfileRepository extends JpaRepository<Profile, Long> {

    boolean existsByEmailAddress(String emailAddress);

    boolean existsByAccountIdAndIdentificationNumber(Long accountId, String identificationNumber);

    Optional<Profile> findByEmailAddressIgnoreCase(String emailAddress);

    @Query("SELECT p FROM Profile p WHERE p.account.id = :accountId AND p.role = 'ADMIN' ORDER BY p.createdAt DESC")
    List<Profile> findAdministratorsByAccountId(@Param("accountId") Long accountId);

    /**
     * Paginated lookups for an account's profiles. With 300+ profiles per account these must never be loaded as a
     * single unbounded list/collection - always page through them.
     */
    Page<Profile> findByAccountId(Long accountId, Pageable pageable);

    @Query(value = "SELECT p FROM Profile p WHERE p.account.id = :accountId AND (" +
            "LOWER(p.firstName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(p.lastName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(p.emailAddress) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(p.identificationNumber) LIKE LOWER(CONCAT('%', :search, '%')))",
            countQuery = "SELECT COUNT(p) FROM Profile p WHERE p.account.id = :accountId AND (" +
            "LOWER(p.firstName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(p.lastName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(p.emailAddress) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(p.identificationNumber) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Profile> searchByAccountId(@Param("accountId") Long accountId, @Param("search") String search, Pageable pageable);

    Page<Profile> findByAccountIdAndRole(Long accountId, Role role, Pageable pageable);

    Page<Profile> findByAccountIdAndRoleAndStatus(Long accountId, Role role, AccountStatus status, Pageable pageable);
}

