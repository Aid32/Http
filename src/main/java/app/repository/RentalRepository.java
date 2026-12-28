package app.repository;

import app.domain.Rental;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RentalRepository extends JpaRepository<Rental, Long> {
    Optional<Rental> findByEquipmentIdAndReturnedAtIsNull(Long equipmentId);
    List<Rental> findByMemberIdAndReturnedAtIsNull(Long memberId);
    long countByMemberIdAndReturnedAtIsNull(Long memberId);
    boolean existsByEquipmentIdAndReturnedAtIsNull(Long equipmentId);
}