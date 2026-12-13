import app.domain.*;
import app.repository.EquipmentRepository;
import app.repository.MemberRepository;
import app.service.RentalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RentalServiceTest {

    @Mock EquipmentRepository equipmentRepo;
    @Mock MemberRepository memberRepo;

    RentalService service;

    @BeforeEach
    void setUp() {
        service = new RentalService(equipmentRepo, memberRepo);
    }

    @Test
    void createEquipment_success() {
        when(equipmentRepo.nextId()).thenReturn(1L);
        when(equipmentRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Equipment e = service.createEquipment("Велосипед", "BIKE", null);

        assertThat(e.getId()).isEqualTo(1L);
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
        when(equipmentRepo.nextId()).thenReturn(1L);
        when(equipmentRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Equipment e = service.createEquipment("X", "Y", EquipmentStatus.MAINTENANCE);
        assertThat(e.getStatus()).isEqualTo(EquipmentStatus.MAINTENANCE);
    }

    @Test
    void listEquipment_filtersByStatusAndType() {
        Equipment a = eq(1, "A", "BIKE", EquipmentStatus.AVAILABLE);
        Equipment b = eq(2, "B", "BIKE", EquipmentStatus.MAINTENANCE);
        Equipment c = eq(3, "C", "TENT", EquipmentStatus.AVAILABLE);
        when(equipmentRepo.findAll()).thenReturn(List.of(a, b, c));

        assertThat(service.listEquipment(null, null)).containsExactly(a, b, c);
        assertThat(service.listEquipment(EquipmentStatus.AVAILABLE, null)).containsExactly(a, c);
        assertThat(service.listEquipment(null, "bike")).containsExactly(a, b);
        assertThat(service.listEquipment(EquipmentStatus.AVAILABLE, "BIKE")).containsExactly(a);
        assertThat(service.listEquipment(EquipmentStatus.RENTED, "BIKE")).isEmpty();
    }

    @Test
    void getEquipment_found() {
        Equipment e = eq(1, "A", "B", EquipmentStatus.AVAILABLE);
        when(equipmentRepo.findById(1L)).thenReturn(Optional.of(e));
        assertThat(service.getEquipment(1L)).isSameAs(e);
    }

    @Test
    void getEquipment_notFound() {
        when(equipmentRepo.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getEquipment(1L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void updateEquipment_nameOnly_ok() {
        Equipment e = eq(1, "A", "B", EquipmentStatus.AVAILABLE);
        when(equipmentRepo.findById(1L)).thenReturn(Optional.of(e));

        service.updateEquipment(1L, "New", null, null);
        assertThat(e.getName()).isEqualTo("New");
        assertThat(e.getType()).isEqualTo("B");
    }

    @Test
    void updateEquipment_empty_badRequest() {
        Equipment e = eq(1, "A", "B", EquipmentStatus.AVAILABLE);
        when(equipmentRepo.findById(1L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.updateEquipment(1L, null, null, null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.BAD_REQUEST);
    }

    @Test
    void updateEquipment_rentedToAvailable_conflict() {
        Equipment e = eq(1, "A", "B", EquipmentStatus.RENTED);
        e.setRentedBy(5L);
        when(equipmentRepo.findById(1L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.updateEquipment(1L, null, null, EquipmentStatus.AVAILABLE))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
    }

    @Test
    void updateEquipment_availableToRented_conflict() {
        Equipment e = eq(1, "A", "B", EquipmentStatus.AVAILABLE);
        when(equipmentRepo.findById(1L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.updateEquipment(1L, null, null, EquipmentStatus.RENTED))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
    }

    @Test
    void updateEquipment_notFound() {
        when(equipmentRepo.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.updateEquipment(1L, "X", null, null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void deleteEquipment_ok() {
        Equipment e = eq(1, "A", "B", EquipmentStatus.AVAILABLE);
        when(equipmentRepo.findById(1L)).thenReturn(Optional.of(e));

        service.deleteEquipment(1L);
        verify(equipmentRepo).deleteById(1L);
    }

    @Test
    void deleteEquipment_rented_conflict() {
        Equipment e = eq(1, "A", "B", EquipmentStatus.RENTED);
        when(equipmentRepo.findById(1L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.deleteEquipment(1L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
        verify(equipmentRepo, never()).deleteById(anyLong());
    }

    @Test
    void createMember_success() {
        when(memberRepo.nextId()).thenReturn(1L);
        when(memberRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Member m = service.createMember("Иван", MembershipType.BASIC);
        assertThat(m.getId()).isEqualTo(1L);
        assertThat(m.getMembershipType()).isEqualTo(MembershipType.BASIC);
        assertThat(m.getActiveRentals()).isEmpty();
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
    void listMembers_filter() {
        Member a = member(1, "A", MembershipType.BASIC);
        Member b = member(2, "B", MembershipType.PREMIUM);
        Member c = member(3, "C", MembershipType.BASIC);
        when(memberRepo.findAll()).thenReturn(List.of(a, b, c));

        assertThat(service.listMembers(null)).containsExactly(a, b, c);
        assertThat(service.listMembers(MembershipType.BASIC)).containsExactly(a, c);
        assertThat(service.listMembers(MembershipType.PREMIUM)).containsExactly(b);
    }

    @Test
    void updateMember_downgrade_conflictWhenTooManyRentals() {
        Member m = member(1, "A", MembershipType.PREMIUM);
        m.addRental(10);
        m.addRental(11);
        m.addRental(12); // 3 > BASIC.maxRentals(2)
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));

        assertThatThrownBy(() -> service.updateMember(1L, null, MembershipType.BASIC))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
        assertThat(m.getMembershipType()).isEqualTo(MembershipType.PREMIUM);
    }

    @Test
    void updateMember_downgrade_okWhenEnough() {
        Member m = member(1, "A", MembershipType.PREMIUM);
        m.addRental(10);
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));

        service.updateMember(1L, null, MembershipType.BASIC);
        assertThat(m.getMembershipType()).isEqualTo(MembershipType.BASIC);
    }

    @Test
    void updateMember_empty_badRequest() {
        Member m = member(1, "A", MembershipType.BASIC);
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));

        assertThatThrownBy(() -> service.updateMember(1L, null, null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.BAD_REQUEST);
    }

    @Test
    void deleteMember_ok() {
        Member m = member(1, "A", MembershipType.BASIC);
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));

        service.deleteMember(1L);
        verify(memberRepo).deleteById(1L);
    }

    @Test
    void deleteMember_withActiveRentals_conflict() {
        Member m = member(1, "A", MembershipType.BASIC);
        m.addRental(10);
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));

        assertThatThrownBy(() -> service.deleteMember(1L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
        verify(memberRepo, never()).deleteById(anyLong());
    }

    @Test
    void rent_success_changesState() {
        Member m = member(1, "A", MembershipType.BASIC);
        Equipment e = eq(10, "E", "T", EquipmentStatus.AVAILABLE);
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findById(10L)).thenReturn(Optional.of(e));
        service.rent(1L, 10L);

        assertThat(e.getStatus()).isEqualTo(EquipmentStatus.RENTED);
        assertThat(e.getRentedBy()).isEqualTo(1L);
        assertThat(e.getRentedUntil()).isNotBlank();
        assertThat(m.getActiveRentals()).containsExactly(10L);
    }

    @Test
    void rent_notAvailable_conflict() {
        Member m = member(1, "A", MembershipType.BASIC);
        Equipment e = eq(10, "E", "T", EquipmentStatus.MAINTENANCE);
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findById(10L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.rent(1L, 10L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
        assertThat(m.getActiveRentals()).isEmpty();
    }

    @Test
    void rent_limitExceeded_conflict() {
        Member m = member(1, "A", MembershipType.BASIC);
        m.addRental(1);
        m.addRental(2); // уже 2 из 2
        Equipment e = eq(10, "E", "T", EquipmentStatus.AVAILABLE);
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findById(10L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.rent(1L, 10L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
        assertThat(e.getStatus()).isEqualTo(EquipmentStatus.AVAILABLE);
    }

    @Test
    void rent_premiumCanExceedBasicLimit() {
        Member m = member(1, "A", MembershipType.PREMIUM);
        m.addRental(1);
        m.addRental(2);
        m.addRental(3);
        Equipment e = eq(10, "E", "T", EquipmentStatus.AVAILABLE);
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findById(10L)).thenReturn(Optional.of(e));
        assertThatCode(() -> service.rent(1L, 10L)).doesNotThrowAnyException();
    }

    @Test
    void rent_missingMember_notFound() {
        when(memberRepo.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.rent(1L, 10L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void rent_missingEquipment_notFound() {
        Member m = member(1, "A", MembershipType.BASIC);
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.rent(1L, 10L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void returnEquipment_success_changesState() {
        Member m = member(1, "A", MembershipType.BASIC);
        Equipment e = eq(10, "E", "T", EquipmentStatus.RENTED);
        e.setRentedBy(1L);
        e.setRentedUntil("some-date");
        m.addRental(10);
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findById(10L)).thenReturn(Optional.of(e));
        service.returnEquipment(1L, 10L);

        assertThat(e.getStatus()).isEqualTo(EquipmentStatus.AVAILABLE);
        assertThat(e.getRentedBy()).isNull();
        assertThat(e.getRentedUntil()).isNull();
        assertThat(m.getActiveRentals()).isEmpty();
    }

    @Test
    void returnEquipment_otherMember_conflict() {
        Member m = member(1, "A", MembershipType.BASIC);
        Equipment e = eq(10, "E", "T", EquipmentStatus.RENTED);
        e.setRentedBy(2L);
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findById(10L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.returnEquipment(1L, 10L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
    }

    @Test
    void returnEquipment_alreadyAvailable_conflict() {
        Member m = member(1, "A", MembershipType.BASIC);
        Equipment e = eq(10, "E", "T", EquipmentStatus.AVAILABLE);
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findById(10L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.returnEquipment(1L, 10L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);
    }

    @Test
    void returnEquipment_missingEquipment_notFound() {
        Member m = member(1, "A", MembershipType.BASIC);
        when(memberRepo.findById(1L)).thenReturn(Optional.of(m));
        when(equipmentRepo.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.returnEquipment(1L, 10L))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.NOT_FOUND);
    }

    private static Equipment eq(long id, String name, String type, EquipmentStatus s) {
        Equipment e = new Equipment(id, name, type);
        e.setStatus(s);
        return e;
    }

    private static Member member(long id, String name, MembershipType t) {
        return new Member(id, name, t);
    }
}