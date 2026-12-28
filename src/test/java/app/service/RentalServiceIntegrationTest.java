package app.service;

import app.domain.*;
import app.repository.EquipmentRepository;
import app.repository.MemberRepository;
import app.repository.RentalRepository;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RentalServiceIntegrationTest {

    @Autowired RentalService service;
    @Autowired EquipmentRepository equipmentRepository;
    @Autowired MemberRepository memberRepository;
    @Autowired RentalRepository rentalRepository;
    @Autowired EntityManagerFactory entityManagerFactory;

    @BeforeEach
    void clean() {
        rentalRepository.deleteAll();
        equipmentRepository.deleteAll();
        memberRepository.deleteAll();
    }

    @Test
    void rent_persistsRentalAndChangesEquipmentStatus() {
        Equipment e = service.createEquipment("Bike", "BIKE", null);
        Member m = service.createMember("Ivan", MembershipType.BASIC);

        Rental r = service.rent(m.getId(), e.getId());

        assertThat(r.getId()).isNotNull();
        assertThat(rentalRepository.findById(r.getId())).isPresent();

        Equipment reloaded = equipmentRepository.findById(e.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(EquipmentStatus.RENTED);
    }

    @Test
    void rent_limitExceeded_rollsBackEverything() {
        Equipment e1 = service.createEquipment("E1", "T", null);
        Equipment e2 = service.createEquipment("E2", "T", null);
        Equipment e3 = service.createEquipment("E3", "T", null);
        Member m = service.createMember("Ivan", MembershipType.BASIC);

        service.rent(m.getId(), e1.getId());
        service.rent(m.getId(), e2.getId());

        assertThatThrownBy(() -> service.rent(m.getId(), e3.getId()))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo(ErrorCode.CONFLICT);

        Equipment reloadedE3 = equipmentRepository.findById(e3.getId()).orElseThrow();
        assertThat(reloadedE3.getStatus()).isEqualTo(EquipmentStatus.AVAILABLE);
        assertThat(rentalRepository.count()).isEqualTo(2);
    }

    @Test
    void returnEquipment_marksReturnedAndMakesAvailable() {
        Equipment e = service.createEquipment("Bike", "BIKE", null);
        Member m = service.createMember("Ivan", MembershipType.BASIC);
        service.rent(m.getId(), e.getId());

        service.returnEquipment(m.getId(), e.getId());

        Equipment reloaded = equipmentRepository.findById(e.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(EquipmentStatus.AVAILABLE);

        Rental active = rentalRepository.findByEquipmentIdAndReturnedAtIsNull(e.getId()).orElse(null);
        assertThat(active).isNull();
    }

    @Test
    void listMembers_noNPlusOne() {
        for (int i = 0; i < 30; i++) {
            Equipment e = service.createEquipment("E" + i, "T", null);
            Member m = service.createMember("M" + i, MembershipType.BASIC);
            service.rent(m.getId(), e.getId());
        }

        SessionFactory sf = entityManagerFactory.unwrap(SessionFactory.class);
        sf.getStatistics().setStatisticsEnabled(true);
        sf.getStatistics().clear();

        service.listMembers(null);

        long queryCount = sf.getStatistics().getPrepareStatementCount();
        assertThat(queryCount).isLessThan(5);
    }
}