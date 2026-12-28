package app.repository;

import app.domain.Member;
import app.domain.MembershipType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    @EntityGraph(attributePaths = {"rentals", "rentals.equipment"})
    @Query("select m from Member m where m.membershipType = :type")
    List<Member> findAllByMembershipType(MembershipType type);

    @EntityGraph(attributePaths = {"rentals", "rentals.equipment"})
    @Query("select m from Member m")
    List<Member> findAllWithRentals();

    @EntityGraph(attributePaths = {"rentals", "rentals.equipment"})
    Optional<Member> findWithRentalsById(Long id);
}