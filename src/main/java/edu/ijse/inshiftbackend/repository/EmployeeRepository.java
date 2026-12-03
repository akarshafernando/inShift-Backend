package edu.ijse.inshiftbackend.repository;

import edu.ijse.inshiftbackend.entity.Employee;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByEmpCode(String empCode);
    Optional<Employee> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where e.email = :email")
    Optional<Employee> findByEmailForUpdate(@Param("email") String email);

    boolean existsByEmpCode(String empCode);
    boolean existsByEmail(String email);
    long countByActiveTrue();
    List<Employee> findAllByActiveTrue();

    Optional<Employee> findTopByOrderByEmployeeIdDesc();
}