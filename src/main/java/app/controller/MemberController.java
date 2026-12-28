package app.controller;

import app.domain.*;
import app.dto.*;
import app.service.RentalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/members")
public class MemberController {

    private final RentalService service;
    public MemberController(RentalService service) { this.service = service; }

    @GetMapping
    public List<MemberResponse> list(@RequestParam(required = false) String membershipType) {
        return service.listMembers(parseType(membershipType)).stream()
                .map(MemberController::toResponse)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Member create(@Valid @RequestBody CreateMemberRequest req) {
        return service.createMember(req.name(), req.membershipType());
    }

    @GetMapping("/{id}")
    public MemberResponse get(@PathVariable Long id) {
        return toResponse(service.getMember(id));
    }

    @PutMapping("/{id}")
    public Member update(@PathVariable Long id, @Valid @RequestBody UpdateMemberRequest req) {
        return service.updateMember(id, req.name(), req.membershipType());
    }

    @PatchMapping("/{id}")
    public Member patch(@PathVariable Long id, @Valid @RequestBody UpdateMemberRequest req) {
        return service.updateMember(id, req.name(), req.membershipType());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.deleteMember(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/rentals")
    public ResponseEntity<Void> rent(@PathVariable Long id, @Valid @RequestBody RentRequest req) {
        if (req.equipmentId() == null || req.equipmentId() <= 0)
            throw new DomainException(ErrorCode.BAD_REQUEST, "equipmentId required");
        service.rent(id, req.equipmentId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/rentals/{equipmentId}")
    public ResponseEntity<Void> returnEquipment(@PathVariable Long id, @PathVariable Long equipmentId) {
        service.returnEquipment(id, equipmentId);
        return ResponseEntity.noContent().build();
    }

    private static MembershipType parseType(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return MembershipType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new DomainException(ErrorCode.BAD_REQUEST, "invalid membershipType");
        }
    }

    private static MemberResponse toResponse(Member m) {
        var rentals = m.getRentals().stream()
                .map(r -> new MemberResponse.RentalView(
                        r.getId(),
                        r.getEquipment().getId(),
                        r.getEquipment().getName(),
                        r.isActive()))
                .toList();
        return new MemberResponse(m.getId(), m.getName(), m.getMembershipType(), rentals);
    }
}