package app.controller;

import app.domain.Equipment;
import app.domain.EquipmentStatus;
import app.dto.CreateEquipmentRequest;
import app.dto.UpdateEquipmentRequest;
import app.service.RentalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/equipment")
public class EquipmentController {

    private final RentalService service;
    public EquipmentController(RentalService service) {
        this.service = service;
    }

    @GetMapping
    public List<Equipment> list(@RequestParam(required = false) EquipmentStatus status,
                                @RequestParam(required = false) String type) {
        return service.listEquipment(status, type);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Equipment create(@RequestBody CreateEquipmentRequest req) {
        return service.createEquipment(req.name(), req.type(), req.status());
    }

    @GetMapping("/{id}")
    public Equipment get(@PathVariable long id){
        return service.getEquipment(id);
    }

    @PutMapping("/{id}")
    public Equipment update(@PathVariable long id, @RequestBody UpdateEquipmentRequest req) {
        return service.updateEquipment(id, req.name(), req.type(), req.status());
    }

    @PatchMapping("/{id}")
    public Equipment patch(@PathVariable long id, @RequestBody UpdateEquipmentRequest req) {
        return service.updateEquipment(id, req.name(), req.type(), req.status());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.deleteEquipment(id);
        return ResponseEntity.noContent().build();
    }
}
