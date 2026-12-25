package in.ac.project.certify.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDate;

@Entity
public class IssuedCertificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 8)
    private String certificateId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private LocalDate issuedOn;

    // JPA needs an empty constructor to create the object when it reads a row.
    protected IssuedCertificate() {
    }

    public IssuedCertificate(String certificateId, String name, LocalDate issuedOn) {
        this.certificateId = certificateId;
        this.name = name;
        this.issuedOn = issuedOn;
    }

    public Long getId() {
        return id;
    }

    public String getCertificateId() {
        return certificateId;
    }

    public String getName() {
        return name;
    }

    public LocalDate getIssuedOn() {
        return issuedOn;
    }
}
