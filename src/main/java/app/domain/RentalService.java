package app.domain;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

public class RentalService {
    private final Map<Long, Equipment> equipment = new LinkedHashMap<>();
    private final Map<Long, Member> members = new LinkedHashMap<>();
    private final AtomicLong equipmentSeq = new AtomicLong(1);
    private final AtomicLong memberSeq = new AtomicLong(1);

    public synchronized Equipment createEquipment(String name, String type, EquipmentStatus status) {
        if(name == null || name.isBlank() || type == null || type.isBlank())
            throw new DomainException(ErrorCode.BAD_REQUEST, "name and type required");
        Equipment e = new Equipment(equipmentSeq.getAndIncrement(), name, type);
        if (status != null) {
            if (status == EquipmentStatus.RENTED)
                throw new DomainException(ErrorCode.BAD_REQUEST, "cannot create equipment as RENTED");
            e.setStatus(status);
        }
        equipment.put(e.getId(), e);
        return e;
    }

    public synchronized List<Equipment> listEquipment(EquipmentStatus status, String type) {
        List<Equipment> result = new ArrayList<>();
        for (Equipment e : equipment.values()) {
            if (status != null && e.getStatus() != status) continue;
            if (type != null && !type.equalsIgnoreCase(e.getType())) continue;
            result.add(e);
        }
        return result;
    }

    public synchronized Equipment getEquipment(long id){
        Equipment e = equipment.get(id);
        if (e == null)  throw new DomainException(ErrorCode.NOT_FOUND, "equipment not found" + id);
        return e;
    }

    public synchronized Equipment updateEquipment(long id, String name, String type, EquipmentStatus status) {
        Equipment e = getEquipment(id);
        if(name == null && type == null && status == null)
            throw new DomainException(ErrorCode.CONFLICT, "at least one field required");
        if (status != null){
            if(e.getStatus() == EquipmentStatus.RENTED && status != EquipmentStatus.RENTED)
                throw new DomainException(ErrorCode.CONFLICT, "status RENTED can only be set via rental operation");
        }
        if (name != null) e.setName(name);
        if (type != null) e.setType(type);
        if (status != null) e.setStatus(status);
        return e;
    }

    public synchronized void deleteEquipment(long id){
        Equipment e = getEquipment(id);
        if (e.getStatus() == EquipmentStatus.RENTED)
            throw new DomainException(ErrorCode.CONFLICT, "cannot delete rented equipment");
        equipment.remove(id);
    }


}
