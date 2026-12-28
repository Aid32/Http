package app.service;

import app.domain.*;
import app.repository.EquipmentRepository;
import app.repository.MemberRepository;
import app.repository.RentalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RentalServiceTest {

    @Mock EquipmentRepository equipmentRepo;
    @Mock MemberRepository memberRepo;
    @Mock RentalRepository rentalRepo;

    RentalService service;

    @BeforeEach
    void setUp() {
        service = new RentalService(equipmentRepo, memberRepo, rentalRepo);
    }

    private static Rental rental(Member m) {
        return new Rental(m, new Equipment("E", "T"), LocalDateTime.now());
    }

    // ---------- Equipment ----------

    @Test
    void createEquipment_success() {
        when(equipmentRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Equipment e = service.createEquipment("Велосипед", "BIKE", null);

        assertThat(e.getName()).isEqualTo("Велосипед");
        assertThat(e.getType()).isEqualTo("BIKE");
        assertThat(e.getStatus()).isEqualTo(EquipmentStatus.AVAILABLE);
        verify(equipmentRepo).save(e);
    }

    @Test
    void createEquipment_nullName_badRequest() {
        assertThatThrownBy(() -> service.createEquipment(null, "BIKE", null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.BAD_REQUEST);
        verifyNoInteractions(equipmentRepo);
    }

    @Test
    void createEquipment_blankType_badRequest() {
        assertThatThrownBy(() -> service.createEquipment("X", "  ", null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.BAD_REQUEST);
    }

    @Test
    void createEquipment_rentedStatus_badRequest() {
        assertThatThrownBy(() -> service.createEquipment("X", "Y", EquipmentStatus.RENTED))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.BAD_REQUEST);
    }

    @Test
    void createEquipment_maintenanceStatus_ok() {
        when(equipmentRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        Equipment e = service.createEquipment("X", "Y", EquipmentStatus.MAINTENANCE);
        assertThat(e.getStatus()).isEqualTo(EquipmentStatus.MAINTENANCE);
    }

    @Test
    void listEquipment_noFilters_returnsAll() {
        Equipment a = new Equipment("A", "BIKE");
        Equipment b = new Equipment("B", "TENT");
        when(equipmentRepo.findAllWithRentals()).thenReturn(List.of(a, b));

        assertThat(service.listEquipment(null, null)).containsExactly(a, b);
    }

    @Test
    void listEquipment_statusFilter() {
        Equipment a = new Equipment("A", "BIKE");
        when(equipmentRepo.findByStatus(EquipmentStatus.AVAILABLE)).thenReturn(List.of(a));

        assertThat(service.listEquipment(EquipmentStatus.AVAILABLE, null)).containsExactly(a);
    }

    @Test
    void listEquipment_typeFilter() {
        Equipment a = new Equipment("A", "BIKE");
        when(equipmentRepo.findByTypeIgnoreCase("bike")).thenReturn(List.of(a));

        assertThat(service.listEquipment(null, "bike")).containsExactly(a);
    }

    @Test
    void listEquipment_bothFilters() {
        Equipment a = new Equipment("A", "BIKE");
        when(equipmentRepo.findByStatusAndTypeIgnoreCase(EquipmentStatus.AVAILABLE, "BIKE"))
                .thenReturn(List.of(a));

        assertThat(service.listEquipment(EquipmentStatus.AVAILABLE, "BIKE")).containsExactly(a);
    }

    @Test
    void getEquipment_found() {
        Equipment e = new Equipment("A", "B");
        when(equipmentRepo.findWithRentalsById(1L)).thenReturn(Optional.of(e));
        assertThat(service.getEquipment(1L)).isSameAs(e);
    }

    @Test
    void getEquipment_notFound() {
        when(equipmentRepo.findWithRentalsById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getEquipment(1L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void updateEquipment_nameOnly_ok() {
        Equipment e = new Equipment("A", "B");
        when(equipmentRepo.findWithRentalsById(1L)).thenReturn(Optional.of(e));

        service.updateEquipment(1L, "New", null, null);
        assertThat(e.getName()).isEqualTo("New");
        assertThat(e.getType()).isEqualTo("B");
    }

    @Test
    void updateEquipment_empty_badRequest() {
        Equipment e = new Equipment("A", "B");
        when(equipmentRepo.findWithRentalsById(1L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.updateEquipment(1L, null, null, null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.BAD_REQUEST);
    }

    @Test
    void updateEquipment_rentedToAvailable_conflict() {
        Equipment e = new Equipment("A", "B");
        e.setStatus(EquipmentStatus.RENTED);
        when(equipmentRepo.findWithRentalsById(1L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.updateEquipment(1L, null, null, EquipmentStatus.AVAILABLE))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
    }

    @Test
    void updateEquipment_availableToRented_conflict() {
        Equipment e = new Equipment("A", "B");
        when(equipmentRepo.findWithRentalsById(1L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.updateEquipment(1L, null, null, EquipmentStatus.RENTED))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
    }

    @Test
    void updateEquipment_notFound() {
        when(equipmentRepo.findWithRentalsById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.updateEquipment(1L, "X", null, null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void deleteEquipment_ok() {
        Equipment e = new Equipment("A", "B");
        when(equipmentRepo.findWithRentalsById(1L)).thenReturn(Optional.of(e));
        when(rentalRepo.existsByEquipmentIdAndReturnedAtIsNull(1L)).thenReturn(false);

        service.deleteEquipment(1L);
        verify(equipmentRepo).delete(e);
    }

    @Test
    void deleteEquipment_rented_conflict() {
        Equipment e = new Equipment("A", "B");
        e.setStatus(EquipmentStatus.RENTED);
        when(equipmentRepo.findWithRentalsById(1L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.deleteEquipment(1L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
        verify(equipmentRepo, never()).delete(any());
    }

    @Test
    void deleteEquipment_activeRental_conflict() {
        Equipment e = new Equipment("A", "B");
        when(equipmentRepo.findWithRentalsById(1L)).thenReturn(Optional.of(e));
        when(rentalRepo.existsByEquipmentIdAndReturnedAtIsNull(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.deleteEquipment(1L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
        verify(equipmentRepo, never()).delete(any());
    }

    // ---------- Member ----------

    @Test
    void createMember_success() {
        when(memberRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Member m = service.createMember("Иван", MembershipType.BASIC);
        assertThat(m.getMembershipType()).isEqualTo(MembershipType.BASIC);
        assertThat(m.getRentals()).isEmpty();
    }

    @Test
    void createMember_nullType_badRequest() {
        assertThatThrownBy(() -> service.createMember("X", null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.BAD_REQUEST);
    }

    @Test
    void createMember_blankName_badRequest() {
        assertThatThrownBy(() -> service.createMember("   ", MembershipType.BASIC))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.BAD_REQUEST);
    }

    @Test
    void listMembers_noFilter_returnsAll() {
        Member a = new Member("A", MembershipType.BASIC);
        when(memberRepo.findAllWithRentals()).thenReturn(List.of(a));

        assertThat(service.listMembers(null)).containsExactly(a);
    }

    @Test
    void listMembers_typeFilter() {
        Member a = new Member("A", MembershipType.BASIC);
        when(memberRepo.findAllByMembershipType(MembershipType.BASIC)).thenReturn(List.of(a));

        assertThat(service.listMembers(MembershipType.BASIC)).containsExactly(a);
    }

    @Test
    void updateMember_downgrade_conflictWhenTooManyRentals() {
        Member m = new Member("A", MembershipType.PREMIUM);
        m.addRental(rental(m));
        m.addRental(rental(m));
        m.addRental(rental(m));
        when(memberRepo.findWithRentalsById(1L)).thenReturn(Optional.of(m));

        assertThatThrownBy(() -> service.updateMember(1L, null, MembershipType.BASIC))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
        assertThat(m.getMembershipType()).isEqualTo(MembershipType.PREMIUM);
    }

    @Test
    void updateMember_downgrade_okWhenEnough() {
        Member m = new Member("A", MembershipType.PREMIUM);
        m.addRental(rental(m));
        when(memberRepo.findWithRentalsById(1L)).thenReturn(Optional.of(m));

        service.updateMember(1L, null, MembershipType.BASIC);
        assertThat(m.getMembershipType()).isEqualTo(MembershipType.BASIC);
    }

    @Test
    void updateMember_empty_badRequest() {
        Member m = new Member("A", MembershipType.BASIC);
        when(memberRepo.findWithRentalsById(1L)).thenReturn(Optional.of(m));

        assertThatThrownBy(() -> service.updateMember(1L, null, null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.BAD_REQUEST);
    }

    @Test
    void deleteMember_ok() {
        Member m = new Member("A", MembershipType.BASIC);
        when(memberRepo.findWithRentalsById(1L)).thenReturn(Optional.of(m));

        service.deleteMember(1L);
        verify(memberRepo).delete(m);
    }

    @Test
    void deleteMember_withActiveRentals_conflict() {
        Member m = new Member("A", MembershipType.BASIC);
        m.addRental(rental(m));
        when(memberRepo.findWithRentalsById(1L)).thenReturn(Optional.of(m));

        assertThatThrownBy(() -> service.deleteMember(1L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
        verify(memberRepo, never()).delete(any());
    }

    // ---------- Rent / Return ----------

    @Test
    void rent_success_changesState() {
        Member m = new Member("A", MembershipType.BASIC);
        Equipment e = new Equipment("E", "T");
        when(memberRepo.findWithRentalsById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findWithRentalsById(10L)).thenReturn(Optional.of(e));
        when(rentalRepo.countByMemberIdAndReturnedAtIsNull(1L)).thenReturn(0L);
        when(rentalRepo.existsByEquipmentIdAndReturnedAtIsNull(10L)).thenReturn(false);
        when(rentalRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Rental r = service.rent(1L, 10L);

        assertThat(e.getStatus()).isEqualTo(EquipmentStatus.RENTED);
        assertThat(r.isActive()).isTrue();
        assertThat(r.getMember()).isSameAs(m);
        assertThat(r.getEquipment()).isSameAs(e);
    }

    @Test
    void rent_notAvailable_conflict() {
        Member m = new Member("A", MembershipType.BASIC);
        Equipment e = new Equipment("E", "T");
        e.setStatus(EquipmentStatus.MAINTENANCE);
        when(memberRepo.findWithRentalsById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findWithRentalsById(10L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.rent(1L, 10L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
        verify(rentalRepo, never()).save(any());
    }

    @Test
    void rent_limitExceeded_conflict() {
        Member m = new Member("A", MembershipType.BASIC);
        Equipment e = new Equipment("E", "T");
        when(memberRepo.findWithRentalsById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findWithRentalsById(10L)).thenReturn(Optional.of(e));
        when(rentalRepo.countByMemberIdAndReturnedAtIsNull(1L)).thenReturn(2L);

        assertThatThrownBy(() -> service.rent(1L, 10L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
        assertThat(e.getStatus()).isEqualTo(EquipmentStatus.AVAILABLE);
    }

    @Test
    void rent_missingMember_notFound() {
        when(memberRepo.findWithRentalsById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.rent(1L, 10L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void rent_missingEquipment_notFound() {
        Member m = new Member("A", MembershipType.BASIC);
        when(memberRepo.findWithRentalsById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findWithRentalsById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.rent(1L, 10L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void returnEquipment_success_changesState() {
        Member m = new Member("A", MembershipType.BASIC);
        Equipment e = new Equipment("E", "T");
        e.setStatus(EquipmentStatus.RENTED);
        Rental r = new Rental(m, e, LocalDateTime.now());
        when(memberRepo.findWithRentalsById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findWithRentalsById(10L)).thenReturn(Optional.of(e));
        when(rentalRepo.findByEquipmentIdAndReturnedAtIsNull(10L)).thenReturn(Optional.of(r));

        service.returnEquipment(1L, 10L);

        assertThat(e.getStatus()).isEqualTo(EquipmentStatus.AVAILABLE);
        assertThat(r.isActive()).isFalse();
        assertThat(r.getReturnedAt()).isNotNull();
    }

    @Test
    void returnEquipment_otherMember_conflict() {
        Member m = new Member("A", MembershipType.BASIC);
        Equipment e = new Equipment("E", "T");
        e.setStatus(EquipmentStatus.RENTED);
        Member other = new Member("B", MembershipType.BASIC);
        Rental r = new Rental(other, e, LocalDateTime.now());
        when(memberRepo.findWithRentalsById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findWithRentalsById(10L)).thenReturn(Optional.of(e));
        when(rentalRepo.findByEquipmentIdAndReturnedAtIsNull(10L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> service.returnEquipment(1L, 10L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
    }

    @Test
    void returnEquipment_alreadyAvailable_conflict() {
        Member m = new Member("A", MembershipType.BASIC);
        Equipment e = new Equipment("E", "T");
        when(memberRepo.findWithRentalsById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findWithRentalsById(10L)).thenReturn(Optional.of(e));
        when(rentalRepo.findByEquipmentIdAndReturnedAtIsNull(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.returnEquipment(1L, 10L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
    }
}