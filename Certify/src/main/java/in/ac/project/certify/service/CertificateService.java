package in.ac.project.certify.service;

import in.ac.project.certify.model.CertificateContainer;
import in.ac.project.certify.model.IssuedCertificate;
import in.ac.project.certify.repository.IssuedCertificateRepository;
import in.ac.project.certify.util.CsvReader;
import in.ac.project.certify.util.FileValidator;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class CertificateService {

    private static final long MAX_TEMPLATE_SIZE = 10 * 1024 * 1024;
    private static final long MAX_CSV_SIZE = 5 * 1024 * 1024;
    private static final int MAX_NAMES = 500;

    private final FontService fontService;
    private final QrCodeService qrCodeService;
    private final IssuedCertificateRepository repository;

    public CertificateService(FontService fontService, QrCodeService qrCodeService,
            IssuedCertificateRepository repository) {
        this.fontService = fontService;
        this.qrCodeService = qrCodeService;
        this.repository = repository;
    }

    public byte[] generateCertificates(CertificateContainer form) throws Exception {
        validateForm(form);

        BufferedImage template = ImageIO.read(form.getTemplate().getInputStream());
        if (template == null) {
            throw new IllegalArgumentException("Invalid template image.");
        }
        if (form.isAddQrCode()) {
            qrCodeService.validateSize(form, template);
        }

        List<String> names = CsvReader.readNames(form.getCsv().getBytes());
        validateNames(names, form.getFont());

        Set<String> usedFileNames = new HashSet<>();
        List<IssuedCertificate> issuedCertificates = new ArrayList<>();
        ByteArrayOutputStream zipBytes = new ByteArrayOutputStream();

        try (ZipOutputStream zip = new ZipOutputStream(zipBytes)) {
            for (String name : names) {
                // Stays null when the checkbox is not ticked, so no QR code is drawn.
                String certificateId = form.isAddQrCode() ? createCertificateId() : null;

                BufferedImage certificate = drawCertificate(template, name, certificateId, form);
                zip.putNextEntry(new ZipEntry(createFileName(name, usedFileNames)));
                ImageIO.write(certificate, "png", zip);

                if (certificateId != null) {
                    issuedCertificates.add(new IssuedCertificate(certificateId, name, LocalDate.now()));
                }
            }
        }

        if (!issuedCertificates.isEmpty()) {
            repository.saveAll(issuedCertificates);
        }
        return zipBytes.toByteArray();
    }

    private BufferedImage drawCertificate(BufferedImage template, String name, String certificateId,
            CertificateContainer form) throws Exception {

        BufferedImage certificate = new BufferedImage(
                template.getWidth(), template.getHeight(), BufferedImage.TYPE_INT_RGB);

        Graphics2D g2d = certificate.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.drawImage(template, 0, 0, null);

        int style = (form.isBold() ? Font.BOLD : 0) + (form.isItalic() ? Font.ITALIC : 0);
        Font font = fontService.getFont(form.getFont(), style, form.getFontSize());

        g2d.setColor(Color.decode(form.getFontColor()));
        fontService.drawCentered(g2d, name, font, form.getNameX(), form.getNameY());

        if (certificateId != null) {
            qrCodeService.drawQrCode(g2d, certificate, certificateId, form);
        }

        g2d.dispose();
        return certificate;
    }

    private String createCertificateId() {
        return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /** John_Doe_Certificate.png, and John_Doe_2_Certificate.png if the name is repeated. */
    private String createFileName(String name, Set<String> usedFileNames) {
        // Keep letters and digits of every language, and remove characters not allowed in file names.
        String baseName = name
                .replaceAll("\\s+", "_")
                .replaceAll("[^\\p{L}\\p{M}\\p{N}._-]", "")
                .replaceAll("^[._]+|[._]+$", "");

        if (baseName.isEmpty()) {
            baseName = "Recipient";
        }

        String fileName = baseName;
        int number = 2;
        // add() returns false if the name is already used. Windows treats "John" and "john" as the same.
        while (!usedFileNames.add(fileName.toLowerCase())) {
            fileName = baseName + "_" + number++;
        }
        return fileName + "_Certificate.png";
    }

    private void validateForm(CertificateContainer form) {
        MultipartFile template = form.getTemplate();
        MultipartFile csv = form.getCsv();

        check(template != null && !template.isEmpty(), "Template image is required.");
        check(FileValidator.isValidImageFile(template),
                "Invalid template image. Please upload a JPG, PNG, GIF, BMP, or WEBP image.");
        check(template.getSize() <= MAX_TEMPLATE_SIZE, "Template image is too large. Maximum size is 10 MB.");

        check(csv != null && !csv.isEmpty(), "CSV file is empty. Please upload a CSV containing student names.");
        check(FileValidator.isValidCsvFile(csv), "Invalid CSV file. Please upload a valid .csv file.");
        check(csv.getSize() <= MAX_CSV_SIZE, "CSV file is too large. Maximum size is 5 MB.");

        check(form.getNameX() >= 0 && form.getNameY() >= 0, "Coordinates must be positive.");
        check(fontService.isSupported(form.getFont()), "Unsupported font: " + form.getFont());
        check(form.getFontSize() >= 1 && form.getFontSize() <= 200, "Font size must be between 1 and 200.");
    }

    private void validateNames(List<String> names, String font) {
        check(!names.isEmpty(), "CSV file is empty or contains no student names.");
        check(names.size() <= MAX_NAMES,
                "CSV contains too many records. A maximum of 500 certificates can be generated per request.");

        // Without this check, Java draws empty boxes for letters the font does not have.
        List<String> unsupported = names.stream()
                .filter(name -> !fontService.canDisplay(name, font))
                .limit(5)
                .toList();
        check(unsupported.isEmpty(), "The font '" + font + "' cannot display these names: "
                + String.join(", ", unsupported)
                + ". For Marathi or Hindi names, choose 'Noto Sans Devanagari'.");
    }

    private void check(boolean valid, String errorMessage) {
        if (!valid) {
            throw new IllegalArgumentException(errorMessage);
        }
    }
}
