package in.ac.project.certify.service;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import in.ac.project.certify.model.CertificateContainer;
import in.ac.project.certify.model.IssuedCertificate;
import in.ac.project.certify.repository.IssuedCertificateRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class QrCodeCertificateTest {

    @Autowired
    private CertificateService service;

    @Autowired
    private IssuedCertificateRepository repository;

    @Test
    void qrCodeContainsAnIdSavedInTheDatabase() throws Exception {
        byte[] zip = service.generateCertificates(createForm());

        String link = readQrCode(readFirstImage(zip));
        String certificateId = link.substring(link.lastIndexOf("/") + 1);

        assertEquals("http://localhost:8080/verify/" + certificateId, link);

        IssuedCertificate saved = repository.findByCertificateId(certificateId).orElseThrow();
        assertEquals("Ritesh Mete", saved.getName());
    }

    @Test
    void qrCodeAppearsWhereTheUserPlacedIt() throws Exception {
        CertificateContainer form = createForm();
        form.setQrX(200);
        form.setQrY(200);
        form.setQrSizePercent(20);

        BufferedImage certificate = readFirstImage(service.generateCertificates(form));

        // The template is 800 x 400, so a QR code centred at x = 200 is in the left half.
        BufferedImage leftHalf = certificate.getSubimage(0, 0, 400, 400);
        assertTrue(readQrCode(leftHalf).contains("/verify/"));
    }

    private CertificateContainer createForm() throws Exception {
        CertificateContainer form = new CertificateContainer(
                new MockMultipartFile("template", "template.png", "image/png", blankPng()),
                new MockMultipartFile("csv", "names.csv", "text/csv", "Name\nRitesh Mete\n".getBytes()),
                400, 200, "Arial", 40, false, false, "#FFFFFF");
        form.setAddQrCode(true);
        return form;
    }

    private byte[] blankPng() throws Exception {
        BufferedImage image = new BufferedImage(800, 400, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private BufferedImage readFirstImage(byte[] zip) throws Exception {
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            in.getNextEntry();
            return ImageIO.read(in);
        }
    }

    private String readQrCode(BufferedImage image) throws Exception {
        BinaryBitmap bitmap = new BinaryBitmap(
                new HybridBinarizer(new BufferedImageLuminanceSource(image)));
        return new MultiFormatReader().decode(bitmap).getText();
    }
}
