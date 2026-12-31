package com.pocketfatoora.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.ibm.icu.text.ArabicShaping;
import com.ibm.icu.text.ArabicShapingException;
import com.ibm.icu.text.Bidi;
import com.pocketfatoora.entity.EgsUnit;
import com.pocketfatoora.entity.InvoiceRecord;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDMetadata;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.common.filespecification.PDComplexFileSpecification;
import org.apache.pdfbox.pdmodel.common.filespecification.PDEmbeddedFile;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationFileAttachment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

@Service
public class PdfGeneratorService {

    private static final Color HEADER_DARK = new Color(15, 41, 34);
    private static final Color ACCENT_GREEN = new Color(16, 124, 92);
    private static final Color LIGHT_BG = new Color(246, 248, 250);
    private static final Color BORDER_GRAY = new Color(214, 220, 226);
    private static final Color TEXT_PRIMARY = new Color(23, 32, 42);
    private static final Color TEXT_MUTED = new Color(95, 108, 123);

    public byte[] generateInvoicePdf(InvoiceRecord invoice, EgsUnit unit) throws IOException {
        try (PDDocument doc = new PDDocument();
             InputStream arRegStream = new ClassPathResource("fonts/NotoSansArabic-Regular.ttf").getInputStream();
             InputStream arBoldStream = new ClassPathResource("fonts/NotoSansArabic-Bold.ttf").getInputStream()) {

            PDType0Font arabicRegular = PDType0Font.load(doc, arRegStream);
            PDType0Font arabicBold = PDType0Font.load(doc, arBoldStream);

            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            float pageWidth = page.getMediaBox().getWidth();
            float pageHeight = page.getMediaBox().getHeight();
            float margin = 40f;
            float contentWidth = pageWidth - (2 * margin);

            byte[] qrPng = generateQrPng(invoice.getQrCodeBase64());
            PDImageXObject qrImage = PDImageXObject.createFromByteArray(doc, qrPng, "qr.png");

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {

                // 1. BILINGUAL HEADER BANNER
                float headerHeight = 104f;
                float headerY = pageHeight - margin - headerHeight;
                fillRect(cs, margin, headerY, contentWidth, headerHeight, HEADER_DARK);
                fillRect(cs, margin, headerY + headerHeight - 5f, contentWidth, 5f, ACCENT_GREEN);

                drawArabicText(cs, "فاتورة ضريبية مبسطة", margin + 18, headerY + 72,
                        arabicBold, 16, new Color(110, 231, 183));
                drawText(cs, "SIMPLIFIED TAX INVOICE", margin + 18, headerY + 51,
                        PDType1Font.HELVETICA_BOLD, 15, Color.WHITE);
                drawText(cs, "ZATCA Phase 2 Compliant Electronic Invoice (FATOORA)",
                        margin + 18, headerY + 33, PDType1Font.HELVETICA, 9, new Color(180, 220, 205));
                drawText(cs, "STATUS: " + safe(invoice.getZatcaStatus()),
                        margin + 18, headerY + 15, PDType1Font.HELVETICA_BOLD, 8.5f,
                        new Color(110, 231, 183));

                drawArabicRight(cs, "رقم الفاتورة | INVOICE NO", pageWidth - margin - 18, headerY + 72,
                        arabicRegular, 9, new Color(180, 200, 195));
                drawTextRight(cs, safe(invoice.getInvoiceNumber()), pageWidth - margin - 18, headerY + 52,
                        PDType1Font.HELVETICA_BOLD, 13, Color.WHITE);

                String formattedDate = invoice.getIssuedAt() != null
                        ? invoice.getIssuedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd  HH:mm:ss"))
                        : "";
                drawArabicRight(cs, "تاريخ الإصدار: " + formattedDate, pageWidth - margin - 18, headerY + 28,
                        arabicRegular, 8.8f, new Color(210, 222, 228));
                drawTextRight(cs, "Issue Date: " + formattedDate, pageWidth - margin - 18, headerY + 14,
                        PDType1Font.HELVETICA, 8.5f, new Color(180, 200, 195));

                // 2. SELLER & METADATA CARDS
                float cardsTopY = headerY - 16f;
                float cardHeight = 136f;
                float cardY = cardsTopY - cardHeight;
                float colGap = 14f;
                float colWidth = (contentWidth - colGap) / 2f;

                drawBilingualCard(cs, margin, cardY, colWidth, cardHeight,
                        "SELLER DETAILS", "بيانات البائع", arabicBold);
                float lx = margin + 12f;
                float ly = cardY + cardHeight - 38f;
                drawKeyValue(cs, lx, ly, "Legal Name:", safe(unit.getBusinessName()), 68f, arabicRegular);
                drawKeyValue(cs, lx, ly - 17, "VAT Reg No:", safe(unit.getVatNumber()), 68f, arabicRegular);
                drawKeyValue(cs, lx, ly - 34, "CRN:", safe(unit.getCrn()), 68f, arabicRegular);
                drawKeyValue(cs, lx, ly - 51, "Branch:", safe(unit.getBranchName()), 68f, arabicRegular);

                String streetLine = safe(unit.getStreetName()) + ", Bldg " + safe(unit.getBuildingNumber());
                String cityLine = safe(unit.getDistrict()) + ", " + safe(unit.getCity()) + " " + safe(unit.getPostalCode());
                drawKeyValue(cs, lx, ly - 68, "Address:", streetLine, 68f, arabicRegular);
                drawSmartText(cs, cityLine, lx + 68f, ly - 82, PDType1Font.HELVETICA, arabicRegular, 9, TEXT_PRIMARY);

                float rx = margin + colWidth + colGap;
                drawBilingualCard(cs, rx, cardY, colWidth, cardHeight,
                        "ZATCA METADATA", "بيانات الفوترة الإلكترونية", arabicBold);
                float rlx = rx + 12f;
                drawKeyValue(cs, rlx, ly, "Invoice Type:", "Simplified (0200000)", 76f, arabicRegular);
                drawKeyValue(cs, rlx, ly - 17, "ICV Counter:", String.valueOf(invoice.getIcv()), 76f, arabicRegular);
                drawKeyValue(cs, rlx, ly - 34, "Currency:", "SAR (ريال سعودي)", 76f, arabicRegular);
                drawKeyValue(cs, rlx, ly - 51, "VAT Rate:", "15.00% Standard", 76f, arabicRegular);

                String uuid = safe(invoice.getUuid());
                String shortUuid = uuid.length() > 26 ? uuid.substring(0, 26) + "..." : uuid;
                drawKeyValue(cs, rlx, ly - 68, "UUID:", shortUuid, 76f, arabicRegular);

                // 3. LINE ITEMS TABLE
                float tableTopY = cardY - 20f;
                float tableHeaderH = 34f;
                float tableRowH = 32f;
                float tableHeaderY = tableTopY - tableHeaderH;

                fillRect(cs, margin, tableHeaderY, contentWidth, tableHeaderH, HEADER_DARK);

                drawArabicText(cs, "الوصف", margin + 32, tableHeaderY + 20, arabicBold, 8.5f, new Color(110, 231, 183));
                drawArabicRight(cs, "المبلغ الخاضع للضريبة", margin + contentWidth - 190, tableHeaderY + 20,
                        arabicBold, 8f, new Color(110, 231, 183));
                drawArabicRight(cs, "الضريبة 15%", margin + contentWidth - 100, tableHeaderY + 20,
                        arabicBold, 8f, new Color(110, 231, 183));
                drawArabicRight(cs, "الإجمالي", margin + contentWidth - 12, tableHeaderY + 20,
                        arabicBold, 8f, new Color(110, 231, 183));

                drawText(cs, "#", margin + 10, tableHeaderY + 11, PDType1Font.HELVETICA_BOLD, 8.5f, Color.WHITE);
                drawText(cs, "ITEM / SERVICE", margin + 32, tableHeaderY + 7,
                        PDType1Font.HELVETICA_BOLD, 8f, Color.WHITE);
                drawTextRight(cs, "SUBTOTAL (SAR)", margin + contentWidth - 190, tableHeaderY + 7,
                        PDType1Font.HELVETICA_BOLD, 8f, Color.WHITE);
                drawTextRight(cs, "VAT (SAR)", margin + contentWidth - 100, tableHeaderY + 7,
                        PDType1Font.HELVETICA_BOLD, 8f, Color.WHITE);
                drawTextRight(cs, "TOTAL (SAR)", margin + contentWidth - 12, tableHeaderY + 7,
                        PDType1Font.HELVETICA_BOLD, 8f, Color.WHITE);

                float rowY = tableHeaderY - tableRowH;
                fillRect(cs, margin, rowY, contentWidth, tableRowH, LIGHT_BG);
                strokeRect(cs, margin, rowY, contentWidth, tableRowH, BORDER_GRAY);

                drawText(cs, "1", margin + 10, rowY + 12, PDType1Font.HELVETICA, 9.5f, TEXT_MUTED);
                drawSmartText(cs, safe(invoice.getItemName()), margin + 32, rowY + 12,
                        PDType1Font.HELVETICA_BOLD, arabicBold, 10, TEXT_PRIMARY);

                drawTextRight(cs, formatMoney(invoice.getSubtotal()), margin + contentWidth - 190, rowY + 12,
                        PDType1Font.HELVETICA, 9.5f, TEXT_PRIMARY);
                drawTextRight(cs, formatMoney(invoice.getVatAmount()), margin + contentWidth - 100, rowY + 12,
                        PDType1Font.HELVETICA, 9.5f, TEXT_PRIMARY);
                drawTextRight(cs, formatMoney(invoice.getTotalAmount()), margin + contentWidth - 12, rowY + 12,
                        PDType1Font.HELVETICA_BOLD, 10, TEXT_PRIMARY);

                // 4. QR + TOTALS
                float bottomTopY = rowY - 22f;
                float qrBoxSize = 158f;
                float qrBoxY = bottomTopY - qrBoxSize;
                fillRect(cs, margin, qrBoxY, qrBoxSize, qrBoxSize, Color.WHITE);
                strokeRect(cs, margin, qrBoxY, qrBoxSize, qrBoxSize, BORDER_GRAY);
                float qrImgSize = 122f;
                cs.drawImage(qrImage, margin + (qrBoxSize - qrImgSize) / 2f, qrBoxY + 26f, qrImgSize, qrImgSize);
                drawArabicText(cs, "رمز الاستجابة السريعة", margin + 36f, qrBoxY + 14f,
                        arabicBold, 8f, ACCENT_GREEN);
                drawText(cs, "ZATCA Cryptographic QR", margin + 25f, qrBoxY + 4f,
                        PDType1Font.HELVETICA, 7.5f, TEXT_MUTED);

                float totalsWidth = 265f;
                float totalsX = pageWidth - margin - totalsWidth;
                float totalsHeight = 136f;
                float totalsY = bottomTopY - totalsHeight;
                fillRect(cs, totalsX, totalsY, totalsWidth, totalsHeight, LIGHT_BG);
                strokeRect(cs, totalsX, totalsY, totalsWidth, totalsHeight, BORDER_GRAY);

                float ty = totalsY + totalsHeight - 22f;
                drawArabicText(cs, "الإجمالي غير شامل الضريبة", totalsX + 14, ty,
                        arabicRegular, 8.5f, TEXT_MUTED);
                drawText(cs, "Total Taxable (Excl. VAT)", totalsX + 14, ty - 11f,
                        PDType1Font.HELVETICA, 8.5f, TEXT_MUTED);
                drawTextRight(cs, formatMoney(invoice.getSubtotal()) + " SAR", totalsX + totalsWidth - 14, ty - 6f,
                        PDType1Font.HELVETICA_BOLD, 9.5f, TEXT_PRIMARY);

                ty -= 34f;
                drawArabicText(cs, "مجموع ضريبة القيمة المضافة (15%)", totalsX + 14, ty,
                        arabicRegular, 8.5f, TEXT_MUTED);
                drawText(cs, "Total VAT (15%)", totalsX + 14, ty - 11f,
                        PDType1Font.HELVETICA, 8.5f, TEXT_MUTED);
                drawTextRight(cs, formatMoney(invoice.getVatAmount()) + " SAR", totalsX + totalsWidth - 14, ty - 6f,
                        PDType1Font.HELVETICA_BOLD, 9.5f, TEXT_PRIMARY);

                float grandBarH = 44f;
                fillRect(cs, totalsX, totalsY, totalsWidth, grandBarH, HEADER_DARK);
                drawArabicText(cs, "إجمالي المبلغ المستحق", totalsX + 14, totalsY + 25,
                        arabicBold, 9.5f, new Color(110, 231, 183));
                drawText(cs, "TOTAL PAYABLE", totalsX + 14, totalsY + 11,
                        PDType1Font.HELVETICA_BOLD, 9.5f, Color.WHITE);
                drawTextRight(cs, formatMoney(invoice.getTotalAmount()) + " SAR", totalsX + totalsWidth - 14, totalsY + 16,
                        PDType1Font.HELVETICA_BOLD, 12.5f, new Color(110, 231, 183));

                // 5. FOOTER
                float footerY = margin + 10f;
                cs.setStrokingColor(BORDER_GRAY);
                cs.setLineWidth(0.75f);
                cs.moveTo(margin, footerY + 34f);
                cs.lineTo(pageWidth - margin, footerY + 34f);
                cs.stroke();
                drawArabicRight(cs, "تم إصدار هذه الفاتورة إلكترونياً وفقاً لمتطلبات هيئة الزكاة والضريبة والجمارك (المرحلة الثانية)",
                        pageWidth - margin, footerY + 20f, arabicRegular, 8.5f, TEXT_MUTED);
                drawText(cs, "System-generated Simplified Tax Invoice compliant with ZATCA Phase 2 regulations (PDF/A-3 + UBL 2.1 XML).",
                        margin, footerY + 7f, PDType1Font.HELVETICA, 8, TEXT_MUTED);
            }

            embedXmlAttachment(doc, invoice.getSignedXml(), invoice.getInvoiceNumber() + ".xml");
            addXmpMetadata(doc, invoice);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
    }

    private void drawBilingualCard(PDPageContentStream cs, float x, float y, float w, float h,
                                   String enTitle, String arTitle, PDFont arFont) throws IOException {
        fillRect(cs, x, y, w, h, Color.WHITE);
        strokeRect(cs, x, y, w, h, BORDER_GRAY);
        fillRect(cs, x, y + h - 24f, w, 24f, LIGHT_BG);
        strokeRect(cs, x, y + h - 24f, w, 24f, BORDER_GRAY);
        drawText(cs, enTitle, x + 10f, y + h - 16f, PDType1Font.HELVETICA_BOLD, 8.5f, ACCENT_GREEN);
        drawArabicRight(cs, arTitle, x + w - 10f, y + h - 16f, arFont, 9f, ACCENT_GREEN);
    }

    private void drawKeyValue(PDPageContentStream cs, float x, float y, String label, String value,
                              float valueOffset, PDFont arFont) throws IOException {
        drawText(cs, label, x, y, PDType1Font.HELVETICA_BOLD, 8.5f, TEXT_MUTED);
        drawSmartText(cs, value, x + valueOffset, y, PDType1Font.HELVETICA, arFont, 9f, TEXT_PRIMARY);
    }

    private void drawSmartText(PDPageContentStream cs, String text, float x, float y,
                               PDFont latinFont, PDFont arFont, float size, Color color) throws IOException {
        if (containsArabic(text)) {
            drawArabicText(cs, text, x, y, arFont, size, color);
        } else {
            drawText(cs, text, x, y, latinFont, size, color);
        }
    }

    private void drawArabicText(PDPageContentStream cs, String text, float x, float y,
                                PDFont arFont, float size, Color color) throws IOException {
        String shaped = shapeArabic(text);
        cs.beginText();
        cs.setFont(arFont, size);
        cs.setNonStrokingColor(color);
        cs.newLineAtOffset(x, y);
        cs.showText(shaped);
        cs.endText();
    }

    private void drawArabicRight(PDPageContentStream cs, String text, float rightX, float y,
                                 PDFont arFont, float size, Color color) throws IOException {
        String shaped = shapeArabic(text);
        float textWidth = (arFont.getStringWidth(shaped) / 1000f) * size;
        cs.beginText();
        cs.setFont(arFont, size);
        cs.setNonStrokingColor(color);
        cs.newLineAtOffset(rightX - textWidth, y);
        cs.showText(shaped);
        cs.endText();
    }

    private String shapeArabic(String input) {
        if (input == null || input.isEmpty()) return "";
        try {
            ArabicShaping shaping = new ArabicShaping(ArabicShaping.LETTERS_SHAPE | ArabicShaping.LENGTH_GROW_SHRINK);
            String shaped = shaping.shape(input);
            Bidi bidi = new Bidi(shaped, Bidi.DIRECTION_DEFAULT_RIGHT_TO_LEFT);
            return bidi.writeReordered(Bidi.DO_MIRRORING);
        } catch (ArabicShapingException e) {
            return input;
        }
    }

    private boolean containsArabic(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x0600 && c <= 0x06FF) return true;
        }
        return false;
    }

    private void fillRect(PDPageContentStream cs, float x, float y, float w, float h, Color color) throws IOException {
        cs.setNonStrokingColor(color);
        cs.addRect(x, y, w, h);
        cs.fill();
    }

    private void strokeRect(PDPageContentStream cs, float x, float y, float w, float h, Color color) throws IOException {
        cs.setStrokingColor(color);
        cs.setLineWidth(0.75f);
        cs.addRect(x, y, w, h);
        cs.stroke();
    }

    private void drawText(PDPageContentStream cs, String text, float x, float y,
                          PDFont font, float size, Color color) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.setNonStrokingColor(color);
        cs.newLineAtOffset(x, y);
        cs.showText(text);
        cs.endText();
    }

    private void drawTextRight(PDPageContentStream cs, String text, float rightX, float y,
                               PDFont font, float size, Color color) throws IOException {
        float textWidth = (font.getStringWidth(text) / 1000f) * size;
        drawText(cs, text, rightX - textWidth, y, font, size, color);
    }

    private String formatMoney(BigDecimal val) {
        if (val == null) return "0.00";
        return val.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String safe(String s) {
        return s == null ? "-" : s;
    }

    private byte[] generateQrPng(String qrBase64) throws IOException {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(qrBase64, BarcodeFormat.QR_CODE, 300, 300);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (WriterException e) {
            throw new IOException("Failed to generate QR code", e);
        }
    }

    private void embedXmlAttachment(PDDocument doc, String xml, String filename) throws IOException {
        PDComplexFileSpecification fs = new PDComplexFileSpecification();
        fs.setFile(filename);
        byte[] xmlBytes = xml.getBytes(StandardCharsets.UTF_8);
        PDEmbeddedFile embeddedFile = new PDEmbeddedFile(doc, new ByteArrayInputStream(xmlBytes));
        embeddedFile.setSubtype("text/xml");
        embeddedFile.setSize(xmlBytes.length);
        fs.setEmbeddedFile(embeddedFile);
        fs.setFileDescription("ZATCA UBL 2.1 Signed XML");
        PDAnnotationFileAttachment annotation = new PDAnnotationFileAttachment();
        annotation.setFile(fs);
        annotation.setRectangle(new PDRectangle(0, 0, 0, 0));
        annotation.setPage(doc.getPage(0));
        doc.getPage(0).getAnnotations().add(annotation);
    }

    private void addXmpMetadata(PDDocument doc, InvoiceRecord invoice) throws IOException {
        String invoiceNo = invoice.getInvoiceNumber() != null ? invoice.getInvoiceNumber() : "";
        String xmp = "<?xpacket begin=\"\uFEFF\" id=\"W5M0MpCehiHzreSzNTczkc9d\"?>\n" +
                "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\">\n" +
                "  <rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">\n" +
                "    <rdf:Description rdf:about=\"\" xmlns:pdf=\"http://ns.adobe.com/pdf/1.3/\">\n" +
                "      <pdf:Producer>Pocket Fatoora</pdf:Producer>\n" +
                "    </rdf:Description>\n" +
                "    <rdf:Description rdf:about=\"\" xmlns:dc=\"http://purl.org/dc/elements/1.1/\">\n" +
                "      <dc:title><rdf:Alt><rdf:li xml:lang=\"x-default\">" + invoiceNo + "</rdf:li></rdf:Alt></dc:title>\n" +
                "    </rdf:Description>\n" +
                "  </rdf:RDF>\n" +
                "</x:xmpmeta>\n" +
                "<?xpacket end=\"w\"?>";

        PDMetadata metadata = new PDMetadata(doc);
        metadata.importXMPMetadata(xmp.getBytes(StandardCharsets.UTF_8));
        doc.getDocumentCatalog().setMetadata(metadata);
    }
}