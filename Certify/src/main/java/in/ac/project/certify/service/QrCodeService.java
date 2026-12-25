package in.ac.project.certify.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import in.ac.project.certify.model.CertificateContainer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Map;

/** Creates the QR code and draws it on the certificate. */
@Service
public class QrCodeService {

    private static final int MIN_QR_SIZE = 100;

    private final FontService fontService;
    private final String siteUrl;

    public QrCodeService(FontService fontService, @Value("${site.url}") String siteUrl) {
        this.fontService = fontService;
        this.siteUrl = siteUrl;
    }

    public void validateSize(CertificateContainer form, BufferedImage template) {
        if (form.getQrSizePercent() < 5 || form.getQrSizePercent() > 40) {
            throw new IllegalArgumentException("QR code size must be between 5% and 40%.");
        }

        // QR code + ID text + margins take at most 1.6 times the QR size.
        int spaceNeeded = getQrSize(form, template) * 8 / 5;
        if (template.getWidth() < spaceNeeded || template.getHeight() < spaceNeeded) {
            throw new IllegalArgumentException(
                    "The QR code does not fit on this template. Choose a smaller size or a larger template.");
        }
    }

    public void drawQrCode(Graphics2D g2d, BufferedImage certificate, String certificateId,
            CertificateContainer form) throws WriterException {

        int qrSize = getQrSize(form, certificate);
        int margin = qrSize / 10;
        int textHeight = qrSize / 5;

        int boxWidth = qrSize + 2 * margin;
        int boxHeight = qrSize + textHeight + 2 * margin;
        int maxX = certificate.getWidth() - boxWidth - margin;
        int maxY = certificate.getHeight() - boxHeight - margin;

        // Without a chosen position, use the bottom-right corner.
        // clamp keeps the box inside the image when the user drags it past an edge.
        int boxX = form.getQrX() == null ? maxX : Math.clamp(form.getQrX() - boxWidth / 2, margin, maxX);
        int boxY = form.getQrY() == null ? maxY : Math.clamp(form.getQrY() - boxHeight / 2, margin, maxY);

        g2d.setColor(Color.WHITE);
        g2d.fillRect(boxX, boxY, boxWidth, boxHeight);

        BufferedImage qrCode = createQrCode(siteUrl + "/verify/" + certificateId, qrSize);
        g2d.drawImage(qrCode, boxX + margin, boxY + margin, null);

        g2d.setColor(Color.BLACK);
        g2d.setFont(fontService.getFont("Arial", Font.PLAIN, qrSize / 7));
        int textWidth = g2d.getFontMetrics().stringWidth(certificateId);
        g2d.drawString(certificateId, boxX + (boxWidth - textWidth) / 2, boxY + boxHeight - margin);
    }

    private int getQrSize(CertificateContainer form, BufferedImage image) {
        return Math.max(MIN_QR_SIZE, image.getWidth() * form.getQrSizePercent() / 100);
    }

    private BufferedImage createQrCode(String link, int size) throws WriterException {
        // No built-in margin, because the certificate already has a white box around the QR code.
        Map<EncodeHintType, Integer> hints = Map.of(EncodeHintType.MARGIN, 0);
        BitMatrix matrix = new QRCodeWriter().encode(link, BarcodeFormat.QR_CODE, size, size, hints);
        return MatrixToImageWriter.toBufferedImage(matrix);
    }
}
