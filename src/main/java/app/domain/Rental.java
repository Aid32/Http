package app.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "rentals")
public class Rental {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @Column(name = "rented_at", nullable = false)
    private LocalDateTime rentedAt;

    @Column(name = "returned_at")
    private LocalDateTime returnedAt;

    protected Rental() {}

    public Rental(Member member, Equipment equipment, LocalDateTime rentedAt) {
        this.member = member;
        this.equipment = equipment;
        this.rentedAt = rentedAt;
    }

    public Long getId() { return id; }

    @JsonIgnore
    public Member getMember() { return member; }

    @JsonIgnore
    public Equipment getEquipment() { return equipment; }

    public LocalDateTime getRentedAt() { return rentedAt; }
    public LocalDateTime getReturnedAt() { return returnedAt; }
    public boolean isActive() { return returnedAt == null; }
    public void markReturned(LocalDateTime at) { this.returnedAt = at; }
}