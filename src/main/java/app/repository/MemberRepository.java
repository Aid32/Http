package app.repository;

import app.domain.Member;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class MemberRepository {private final Map<Long, Member> storage = new LinkedHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    public synchronized long nextId(){
        return seq.getAndIncrement();
    }

    public synchronized Member save(Member m) {
        storage.put(m.getId(), m);
        return m;
    }

    public synchronized Optional<Member> findById(long id) {
        return Optional.ofNullable(storage.get(id));
    }

    public synchronized List<Member> findAll() {
        return new ArrayList<>(storage.values());
    }

    public synchronized void deleteById(long id) {
        storage.remove(id);
    }
}

