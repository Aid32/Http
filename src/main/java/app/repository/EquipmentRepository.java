package app.repository;

import app.domain.Equipment;
import app.domain.EquipmentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {

    List<Equipment> findByStatusAndTypeIgnoreCase(EquipmentStatus status, String type);
    List<Equipment> findByStatus(EquipmentStatus status);
    List<Equipment> findByTypeIgnoreCase(String type);

    @EntityGraph(attributePaths = {"rentals"})
    Optional<Equipment> findWithRentalsById(Long id);

    @EntityGraph(attributePaths = {"rentals"})
    @Query("select e from Equipment e")
    List<Equipment> findAllWithRentals();
}