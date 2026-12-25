package in.ac.project.certify.repository;

import in.ac.project.certify.model.IssuedCertificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IssuedCertificateRepository extends JpaRepository<IssuedCertificate, Long> {

    Optional<IssuedCertificate> findByCertificateId(String certificateId);
}
