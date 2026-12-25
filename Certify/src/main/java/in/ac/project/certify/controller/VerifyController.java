package in.ac.project.certify.controller;

import in.ac.project.certify.model.IssuedCertificate;
import in.ac.project.certify.repository.IssuedCertificateRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class VerifyController {

    private final IssuedCertificateRepository repository;

    public VerifyController(IssuedCertificateRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/verify/{certificateId}")
    public String verify(@PathVariable String certificateId, Model model) {
        // null means the ID is not in the database, and the page shows "Not found".
        IssuedCertificate certificate = repository.findByCertificateId(certificateId).orElse(null);
        model.addAttribute("certificate", certificate);
        return "verify";
    }
}
