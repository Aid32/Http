package app.repository;

import app.domain.Member;
import app.domain.MembershipType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    @EntityGraph(attributePaths = {"rentals", "rentals.equipment"})
    List<Member> findAllByMembershipType(MembershipType type);

    @EntityGraph(attributePaths = {"rentals", "rentals.equipment"})
    List<Member> findAll();

    @EntityGraph(attributePaths = {"rentals", "rentals.equipment"})
    Optional<Member> findWithRentalsById(Long id);
}