package app.domain;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "members")
public class Member {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, name = "membership_type")
    private MembershipType membershipType;

    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Rental> rentals = new ArrayList<>();

    @Version
    private Long version;

    protected Member() {}

    public Member(String name, MembershipType membershipType) {
        this.name = name;
        this.membershipType = membershipType;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public MembershipType getMembershipType() { return membershipType; }
    public void setMembershipType(MembershipType membershipType) { this.membershipType = membershipType; }
    public List<Rental> getRentals() { return rentals; }
    public void addRental(Rental rental) { rentals.add(rental); }
    public List<Rental> getActiveRentals() {
        return rentals.stream().filter(Rental::isActive).toList();
    }
}