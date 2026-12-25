package ls.co.elearner.account.repository;

import jakarta.persistence.LockModeType;
import ls.co.elearner.account.entity.Account;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    @Query("SELECT DISTINCT a FROM Account a LEFT JOIN Profile p ON p.account = a WHERE " +
            "LOWER(a.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(a.emailAddress) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(p.firstName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(p.lastName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(p.emailAddress) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Account> findBySearch(@Param("search") String search, Pageable pageable);

    Page<Account> findAll(Pageable pageable);

    @Query(value = "SELECT COUNT(*) > 0 FROM account WHERE school_code = :code", nativeQuery = true)
    boolean existsBySchoolCode(@Param("code") String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") Long id);
}

