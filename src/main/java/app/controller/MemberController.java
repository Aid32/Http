package app.controller;

import app.domain.Equipment;
import app.domain.ErrorCode;
import app.domain.Member;
import app.domain.MembershipType;
import app.dto.*;
import app.service.RentalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/members")
public class MemberController {

    private final RentalService service;
    public MemberController(RentalService service) {
        this.service = service;
    }

    @GetMapping
    public List<Member> list(@RequestParam(required = false) MembershipType membershipType) {
        return service.listMembers(membershipType);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Member create(@RequestBody CreateMemberRequest req) {
        return service.createMember(req.name(), req.membershipType());
    }

    @GetMapping("/{id}")
    public Member get(@PathVariable long id){
        return service.getMember(id);
    }

    @PutMapping("/{id}")
    public Member update(@PathVariable long id, @RequestBody UpdateMemberRequest req) {
        return service.updateMember(id, req.name(), req.membershipType());
    }

    @PatchMapping("/{id}")
    public Member patch(@PathVariable long id, @RequestBody UpdateMemberRequest req) {
        return service.updateMember(id, req.name(), req.membershipType());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.deleteMember(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/rentals")
    public ResponseEntity<Void> rent(@PathVariable long id, @RequestBody RentRequest req) {
        if (req.equipmentId() == null)
            throw new app.domain.DomainException(ErrorCode.BAD_REQUEST, "equipmentId required");
        service.rent(id, req.equipmentId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/rentals/{equipmentId}")
    public ResponseEntity<Void> responseEntity(@PathVariable long id, @PathVariable long equipmentId) {
        service.returnEquipment(id, equipmentId);
        return ResponseEntity.noContent().build();
    }
}
