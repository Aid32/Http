package app.service;

import app.domain.*;
import app.repository.EquipmentRepository;
import app.repository.MemberRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class RentalService {

    private final EquipmentRepository equipmentRepository;
    private final MemberRepository memberRepository;

    public RentalService(EquipmentRepository equipmentRepository, MemberRepository memberRepository) {
        this.equipmentRepository = equipmentRepository;
        this.memberRepository = memberRepository;
    }

    public synchronized Equipment createEquipment(String name, String type, EquipmentStatus status) {
        if (name == null || name.isBlank() || type == null || type.isBlank())
            throw new DomainException(ErrorCode.BAD_REQUEST, "name and type required");
        Equipment e = new Equipment(equipmentRepository.nextId(), name, type);
        if (status != null) {
            if (status == EquipmentStatus.RENTED)
                throw new DomainException(ErrorCode.BAD_REQUEST, "cannot create equipment as RENTED");
            e.setStatus(status);
        }
        return equipmentRepository.save(e);
    }

    public synchronized List<Equipment> listEquipment(EquipmentStatus status, String type) {
        List<Equipment> result = new ArrayList<>();
        for (Equipment e : equipmentRepository.findAll()) {
            if (status != null && e.getStatus() != status) continue;
            if (type != null && !type.equalsIgnoreCase(e.getType())) continue;
            result.add(e);
        }
        return result;
    }

    public synchronized Equipment getEquipment(long id) {
        return equipmentRepository.findById(id)
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND, "equipment not found: " + id));
    }

    public synchronized Equipment updateEquipment(long id, String name, String type, EquipmentStatus status) {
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

    public synchronized void deleteEquipment(long id) {
        Equipment e = getEquipment(id);
        if (e.getStatus() == EquipmentStatus.RENTED)
            throw new DomainException(ErrorCode.CONFLICT, "cannot delete rented equipment");
        equipmentRepository.deleteById(id);
    }

    public synchronized Member createMember(String name, MembershipType type) {
        if (name == null || name.isBlank() || type == null)
            throw new DomainException(ErrorCode.BAD_REQUEST, "name and membershipType required");
        Member m = new Member(memberRepository.nextId(), name, type);
        return memberRepository.save(m);
    }

    public synchronized List<Member> listMembers(MembershipType type) {
        List<Member> result = new ArrayList<>();
        for (Member m : memberRepository.findAll()) {
            if (type != null && m.getMembershipType() != type) continue;
            result.add(m);
        }
        return result;
    }

    public synchronized Member getMember(long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND, "member not found: " + id));
    }

    public synchronized Member updateMember(long id, String name, MembershipType type) {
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

    public synchronized void deleteMember(long id) {
        Member m = getMember(id);
        if (!m.getActiveRentals().isEmpty())
            throw new DomainException(ErrorCode.CONFLICT, "cannot delete member with active rentals");
        memberRepository.deleteById(id);
    }

    public synchronized void rent(long memberId, long equipmentId) {
        Member m = getMember(memberId);
        Equipment e = getEquipment(equipmentId);
        if (e.getStatus() != EquipmentStatus.AVAILABLE)
            throw new DomainException(ErrorCode.CONFLICT, "equipment is not available (status: " + e.getStatus() + ")");
        if (m.getActiveRentals().size() >= m.getMembershipType().maxRentals)
            throw new DomainException(ErrorCode.CONFLICT, "rental limit exceeded (max: " + m.getMembershipType().maxRentals + ")");

        e.setStatus(EquipmentStatus.RENTED);
        e.setRentedBy(memberId);
        e.setRentedUntil(LocalDateTime.now().plusDays(m.getMembershipType().rentalDays).toString());
        m.addRental(equipmentId);
    }

    public synchronized void returnEquipment(long memberId, long equipmentId) {
        Member m = getMember(memberId);
        Equipment e = getEquipment(equipmentId);
        if (e.getStatus() != EquipmentStatus.RENTED || !Objects.equals(e.getRentedBy(), memberId))
            throw new DomainException(ErrorCode.CONFLICT, "equipment is not rented by this member");

        e.setStatus(EquipmentStatus.AVAILABLE);
        e.setRentedBy(null);
        e.setRentedUntil(null);
        m.removeRental(equipmentId);
    }
}