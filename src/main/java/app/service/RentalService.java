package app.service;

import app.domain.*;
import app.repository.EquipmentRepository;
import app.repository.MemberRepository;
import app.repository.RentalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RentalService {

    private final EquipmentRepository equipmentRepository;
    private final MemberRepository memberRepository;
    private final RentalRepository rentalRepository;

    public RentalService(EquipmentRepository equipmentRepository,
                         MemberRepository memberRepository,
                         RentalRepository rentalRepository) {
        this.equipmentRepository = equipmentRepository;
        this.memberRepository = memberRepository;
        this.rentalRepository = rentalRepository;
    }

    @Transactional
    public Equipment createEquipment(String name, String type, EquipmentStatus status) {
        if (name == null || name.isBlank() || type == null || type.isBlank())
            throw new DomainException(ErrorCode.BAD_REQUEST, "name and type required");
        Equipment e = new Equipment(name, type);
        if (status != null) {
            if (status == EquipmentStatus.RENTED)
                throw new DomainException(ErrorCode.BAD_REQUEST, "cannot create equipment as RENTED");
            e.setStatus(status);
        }
        return equipmentRepository.save(e);
    }

    @Transactional(readOnly = true)
    public List<Equipment> listEquipment(EquipmentStatus status, String type) {
        if (status != null && type != null)
            return equipmentRepository.findByStatusAndTypeIgnoreCase(status, type);
        if (status != null)
            return equipmentRepository.findByStatus(status);
        if (type != null)
            return equipmentRepository.findByTypeIgnoreCase(type);
        return equipmentRepository.findAllWithRentals();
    }

    @Transactional(readOnly = true)
    public Equipment getEquipment(Long id) {
        return equipmentRepository.findById(id)
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND, "equipment not found: " + id));
    }

    @Transactional
    public Equipment updateEquipment(Long id, String name, String type, EquipmentStatus status) {
        Equipment e = getEquipment(id);
        if (name == null && type == null && status == null)
            throw new DomainException(ErrorCode.BAD_REQUEST, "at least one field required");

        if (status != null) {
            if (e.getStatus() == EquipmentStatus.RENTED && status != EquipmentStatus.RENTED)
                throw new DomainException(ErrorCode.CONFLICT, "cannot change status while rented; return first");
            if (status == EquipmentStatus.RENTED && e.getStatus() != EquipmentStatus.RENTED)
                throw new DomainException(ErrorCode.CONFLICT, "status RENTED can only be set via rental operation");
        }
        if (name != null) e.setName(name);
        if (type != null) e.setType(type);
        if (status != null) e.setStatus(status);
        return e;
    }

    @Transactional
    public void deleteEquipment(Long id) {
        Equipment e = getEquipment(id);
        if (e.getStatus() == EquipmentStatus.RENTED)
            throw new DomainException(ErrorCode.CONFLICT, "cannot delete rented equipment");
        if (rentalRepository.existsByEquipmentIdAndReturnedAtIsNull(id))
            throw new DomainException(ErrorCode.CONFLICT, "cannot delete equipment with active rental");
        equipmentRepository.delete(e);
    }

    @Transactional
    public Member createMember(String name, MembershipType type) {
        if (name == null || name.isBlank() || type == null)
            throw new DomainException(ErrorCode.BAD_REQUEST, "name and membershipType required");
        return memberRepository.save(new Member(name, type));
    }

    @Transactional(readOnly = true)
    public List<Member> listMembers(MembershipType type) {
        return type == null
                ? memberRepository.findAllWithRentals()
                : memberRepository.findAllByMembershipType(type);
    }

    @Transactional(readOnly = true)
    public Member getMember(Long id) {
        return memberRepository.findWithRentalsById(id)
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND, "member not found: " + id));
    }

    @Transactional
    public Member updateMember(Long id, String name, MembershipType type) {
        Member m = getMember(id);
        if (name == null && type == null)
            throw new DomainException(ErrorCode.BAD_REQUEST, "at least one field required");
        if (type != null && type != m.getMembershipType()) {
            if (m.getActiveRentals().size() > type.maxRentals)
                throw new DomainException(ErrorCode.CONFLICT, "cannot downgrade: too many active rentals");
            m.setMembershipType(type);
        }
        if (name != null) m.setName(name);
        return m;
    }

    @Transactional
    public void deleteMember(Long id) {
        Member m = getMember(id);
        if (!m.getActiveRentals().isEmpty())
            throw new DomainException(ErrorCode.CONFLICT, "cannot delete member with active rentals");
        memberRepository.delete(m);
    }

    /**
     * Транзакционная операция, меняющая два связанных объекта:
     * создаёт Rental и переводит Equipment в RENTED.
     * При любой ошибке не сохраняется ничего.
     */
    @Transactional
    public Rental rent(Long memberId, Long equipmentId) {
        Member m = memberRepository.findWithRentalsById(memberId)
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND, "member not found: " + memberId));
        Equipment e = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND, "equipment not found: " + equipmentId));

        if (e.getStatus() != EquipmentStatus.AVAILABLE)
            throw new DomainException(ErrorCode.CONFLICT, "equipment is not available (status: " + e.getStatus() + ")");
        if (m.getActiveRentals().size() >= m.getMembershipType().maxRentals)
            throw new DomainException(ErrorCode.CONFLICT, "rental limit exceeded (max: " + m.getMembershipType().maxRentals + ")");
        if (rentalRepository.existsByEquipmentIdAndReturnedAtIsNull(equipmentId))
            throw new DomainException(ErrorCode.CONFLICT, "equipment already has active rental");

        e.setStatus(EquipmentStatus.RENTED);
        Rental r = new Rental(m, e, LocalDateTime.now());
        return rentalRepository.save(r);
    }

    @Transactional
    public void returnEquipment(Long memberId, Long equipmentId) {
        Member m = memberRepository.findWithRentalsById(memberId)
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND, "member not found: " + memberId));
        Equipment e = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND, "equipment not found: " + equipmentId));

        Rental r = rentalRepository.findByEquipmentIdAndReturnedAtIsNull(equipmentId)
                .orElseThrow(() -> new DomainException(ErrorCode.CONFLICT, "equipment is not rented"));

        if (!r.getMember().getId().equals(memberId))
            throw new DomainException(ErrorCode.CONFLICT, "equipment is not rented by this member");

        r.markReturned(LocalDateTime.now());
        e.setStatus(EquipmentStatus.AVAILABLE);
    }
}