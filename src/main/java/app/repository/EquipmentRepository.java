package app.repository;

import app.domain.Equipment;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class EquipmentRepository {
    private final Map<Long, Equipment> storage = new LinkedHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    public synchronized long nextId(){
        return seq.getAndIncrement();
    }

    public synchronized Equipment save(Equipment e) {
        storage.put(e.getId(), e);
        return e;
    }

    public synchronized Optional<Equipment> findById(long id) {
        return Optional.ofNullable(storage.get(id));
    }

    public synchronized List<Equipment> findAll() {
        return new ArrayList<>(storage.values());
    }

    public synchronized void deleteById(long id) {
        storage.remove(id);
    }
}
