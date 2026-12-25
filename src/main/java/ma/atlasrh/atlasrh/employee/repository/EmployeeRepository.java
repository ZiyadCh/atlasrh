package ma.atlasrh.atlasrh.employee.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import ma.atlasrh.atlasrh.employee.entity.Employee;

/**
 * EmployeeRepository
 */
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
  boolean existsByDepartement_Id(Long departementId);

  List<Employee> findByDepartement_Id(Long departementId, Sort sort);

  Page<Employee> findByDepartement_Id(Long departementId, Pageable pageable);

  Page<Employee> findByFirstNameContainingIgnoreCase(String firstName, Pageable pageable);

  List<Employee> findByManager_Id(Long managerId, Sort sort);

  Optional<Employee> findByEmailIgnoreCase(String email);
}
