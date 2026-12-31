package com.pocketfatoora.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import org.springframework.stereotype.Service;

@Service
public class UblInvoiceBuilderService {

    // ZATCA protocol constant — Genesis PIH
    public static final String GENESIS_PIH =
        "NWZlY2ViNjZmZmM4NmYzOGQ5NTI3ODZjNmQ2OTZjNzljMmRiYzIzOWRkNGU5MWI0NjcyOWQ3M2EyN2ZiNTdlOQ==";

    private static final String VAT_RATE = "15.00";

    /**
     * Build a compliant Simplified Invoice XML (0200000) — B2C, no buyer required.
     */
    public String buildSimplifiedInvoiceXml(
            String invoiceNumber, String uuid, long icv,
            String previousInvoiceHash,
            String sellerName, String sellerVatNumber, String crn,
            String streetName, String buildingNumber,
            String district, String city, String postalCode,
            String itemName, BigDecimal quantity, BigDecimal unitPriceExclVat
    ) {
        return buildInvoiceXml(
                invoiceNumber, uuid, icv, previousInvoiceHash,
                sellerName, sellerVatNumber, crn,
                streetName, buildingNumber, district, city, postalCode,
                "388", "0200000",
                null, null,
                null, null, null,
                null, null, null, null, null,
                itemName, quantity, unitPriceExclVat
        );
    }

    /**
     * Build a compliant Standard Invoice XML (0100000) — B2B, buyer mandatory.
     */
    public String buildStandardInvoiceXml(
            String invoiceNumber, String uuid, long icv,
            String previousInvoiceHash,
            String sellerName, String sellerVatNumber, String crn,
            String streetName, String buildingNumber,
            String district, String city, String postalCode,
            String buyerName, String buyerVatNumber, String buyerCrn,
            String buyerStreetName, String buyerBuildingNumber,
            String buyerDistrict, String buyerCity, String buyerPostalCode,
            String itemName, BigDecimal quantity, BigDecimal unitPriceExclVat
    ) {
        return buildInvoiceXml(
                invoiceNumber, uuid, icv, previousInvoiceHash,
                sellerName, sellerVatNumber, crn,
                streetName, buildingNumber, district, city, postalCode,
                "388", "0100000",
                null, null,
                buyerName, buyerVatNumber, buyerCrn,
                buyerStreetName, buyerBuildingNumber,
                buyerDistrict, buyerCity, buyerPostalCode,
                itemName, quantity, unitPriceExclVat
        );
    }

    /**
     * Build a compliance sample XML for any of the 6 document types.
     */
    public String buildComplianceSampleXml(
            String invoiceNumber, String uuid, long icv,
            String previousInvoiceHash,
            String sellerName, String sellerVatNumber, String crn,
            String streetName, String buildingNumber,
            String district, String city, String postalCode,
            String invoiceTypeCode, String invoiceTypeName,
            String instructionNote, String billingReferenceId,
            String buyerName, String buyerVatNumber, String buyerCrn,
            String buyerStreetName, String buyerBuildingNumber,
            String buyerDistrict, String buyerCity, String buyerPostalCode,
            String itemName, BigDecimal quantity, BigDecimal unitPriceExclVat
    ) {
        return buildInvoiceXml(
                invoiceNumber, uuid, icv, previousInvoiceHash,
                sellerName, sellerVatNumber, crn,
                streetName, buildingNumber, district, city, postalCode,
                invoiceTypeCode, invoiceTypeName,
                instructionNote, billingReferenceId,
                buyerName, buyerVatNumber, buyerCrn,
                buyerStreetName, buyerBuildingNumber,
                buyerDistrict, buyerCity, buyerPostalCode,
                itemName, quantity, unitPriceExclVat
        );
    }

    private String buildInvoiceXml(
            String invoiceNumber, String uuid, long icv,
            String previousInvoiceHash,
            String sellerName, String sellerVatNumber, String crn,
            String streetName, String buildingNumber,
            String district, String city, String postalCode,
            String invoiceTypeCode, String invoiceTypeName,
            String instructionNote, String billingReferenceId,
            String buyerName, String buyerVatNumber, String buyerCrn,
            String buyerStreetName, String buyerBuildingNumber,
            String buyerDistrict, String buyerCity, String buyerPostalCode,
            String itemName, BigDecimal quantity, BigDecimal unitPriceExclVat
    ) {
        BigDecimal lineExtensionAmount = unitPriceExclVat.multiply(quantity)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal vatRate = new BigDecimal(VAT_RATE);
        BigDecimal taxAmount = lineExtensionAmount.multiply(new BigDecimal("0.15"))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxInclusiveAmount = lineExtensionAmount.add(taxAmount)
                .setScale(2, RoundingMode.HALF_UP);

        String issueDate = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        String issueTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));

        boolean isCreditOrDebit = "381".equals(invoiceTypeCode) || "383".equals(invoiceTypeCode);
        boolean isStandard = "0100000".equals(invoiceTypeName);

        // BillingReference: mandatory for Credit/Debit Notes (BR-KSA-56)
        // MUST appear BEFORE AdditionalDocumentReference per UBL 2.1 sequence
        String billingRef = "";
        if (isCreditOrDebit) {
            String refId = (billingReferenceId != null && !billingReferenceId.trim().isEmpty())
                    ? billingReferenceId : invoiceNumber;
            billingRef = "    <cac:BillingReference>\n" +
                    "        <cac:InvoiceDocumentReference>\n" +
                    "            <cbc:ID>" + escapeXml(refId) + "</cbc:ID>\n" +
                    "            <cbc:UUID>" + UUID.randomUUID() + "</cbc:UUID>\n" +
                    "        </cac:InvoiceDocumentReference>\n" +
                    "    </cac:BillingReference>\n";
        }

        // PaymentMeans: Credit/Debit Notes MUST include InstructionNote (BR-KSA-17)
        String paymentMeans;
        if (isCreditOrDebit) {
            String reason = (instructionNote != null && !instructionNote.trim().isEmpty())
                    ? instructionNote : "Goods returned or price correction";
            paymentMeans = "    <cac:PaymentMeans>\n" +
                    "        <cbc:PaymentMeansCode>10</cbc:PaymentMeansCode>\n" +
                    "        <cbc:InstructionNote>" + escapeXml(reason) + "</cbc:InstructionNote>\n" +
                    "    </cac:PaymentMeans>\n";
        } else {
            paymentMeans = "    <cac:PaymentMeans>\n" +
                    "        <cbc:PaymentMeansCode>10</cbc:PaymentMeansCode>\n" +
                    "    </cac:PaymentMeans>\n";
        }

        // Buyer party: fully dynamic — empty for Simplified, populated for Standard
        String buyerParty;
        if (isStandard && buyerName != null && !buyerName.trim().isEmpty()) {
            buyerParty = "    <cac:AccountingCustomerParty>\n" +
                    "        <cac:Party>\n" +
                    "            <cac:PartyIdentification>\n" +
                    "                <cbc:ID schemeID=\"CRN\">" + escapeXml(buyerCrn) + "</cbc:ID>\n" +
                    "            </cac:PartyIdentification>\n" +
                    "            <cac:PostalAddress>\n" +
                    "                <cbc:StreetName>" + escapeXml(buyerStreetName) + "</cbc:StreetName>\n" +
                    "                <cbc:BuildingNumber>" + escapeXml(buyerBuildingNumber) + "</cbc:BuildingNumber>\n" +
                    "                <cbc:CitySubdivisionName>" + escapeXml(buyerDistrict) + "</cbc:CitySubdivisionName>\n" +
                    "                <cbc:CityName>" + escapeXml(buyerCity) + "</cbc:CityName>\n" +
                    "                <cbc:PostalZone>" + escapeXml(buyerPostalCode) + "</cbc:PostalZone>\n" +
                    "                <cac:Country><cbc:IdentificationCode>SA</cbc:IdentificationCode></cac:Country>\n" +
                    "            </cac:PostalAddress>\n" +
                    "            <cac:PartyTaxScheme>\n" +
                    "                <cbc:CompanyID>" + escapeXml(buyerVatNumber) + "</cbc:CompanyID>\n" +
                    "                <cac:TaxScheme><cbc:ID>VAT</cbc:ID></cac:TaxScheme>\n" +
                    "            </cac:PartyTaxScheme>\n" +
                    "            <cac:PartyLegalEntity>\n" +
                    "                <cbc:RegistrationName>" + escapeXml(buyerName) + "</cbc:RegistrationName>\n" +
                    "            </cac:PartyLegalEntity>\n" +
                    "        </cac:Party>\n" +
                    "    </cac:AccountingCustomerParty>\n";
        } else {
            buyerParty = "    <cac:AccountingCustomerParty/>\n";
        }

        // UBL 2.1 sequence:
        // UBLExtensions -> ProfileID -> ID -> UUID -> IssueDate -> IssueTime
        // -> InvoiceTypeCode -> DocumentCurrencyCode -> TaxCurrencyCode
        // -> BillingReference -> AdditionalDocumentReference (ICV, PIH)
        // -> Signature -> AccountingSupplierParty -> AccountingCustomerParty
        // -> PaymentMeans -> TaxTotal -> LegalMonetaryTotal -> InvoiceLine
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" +
                "<Invoice xmlns=\"urn:oasis:names:specification:ubl:schema:xsd:Invoice-2\" " +
                "xmlns:cac=\"urn:oasis:names:specification:ubl:schema:xsd:CommonAggregateComponents-2\" " +
                "xmlns:cbc=\"urn:oasis:names:specification:ubl:schema:xsd:CommonBasicComponents-2\" " +
                "xmlns:ext=\"urn:oasis:names:specification:ubl:schema:xsd:CommonExtensionComponents-2\">\n" +
                "    <cbc:ProfileID>reporting:1.0</cbc:ProfileID>\n" +
                "    <cbc:ID>" + escapeXml(invoiceNumber) + "</cbc:ID>\n" +
                "    <cbc:UUID>" + uuid + "</cbc:UUID>\n" +
                "    <cbc:IssueDate>" + issueDate + "</cbc:IssueDate>\n" +
                "    <cbc:IssueTime>" + issueTime + "</cbc:IssueTime>\n" +
                "    <cbc:InvoiceTypeCode name=\"" + invoiceTypeName + "\">" + invoiceTypeCode + "</cbc:InvoiceTypeCode>\n" +
                "    <cbc:DocumentCurrencyCode>SAR</cbc:DocumentCurrencyCode>\n" +
                "    <cbc:TaxCurrencyCode>SAR</cbc:TaxCurrencyCode>\n" +
                billingRef +   // <-- BillingReference BEFORE AdditionalDocumentReference
                "    <cac:AdditionalDocumentReference>\n" +
                "        <cbc:ID>ICV</cbc:ID>\n" +
                "        <cbc:UUID>" + icv + "</cbc:UUID>\n" +
                "    </cac:AdditionalDocumentReference>\n" +
                "    <cac:AdditionalDocumentReference>\n" +
                "        <cbc:ID>PIH</cbc:ID>\n" +
                "        <cac:Attachment>\n" +
                "            <cbc:EmbeddedDocumentBinaryObject mimeCode=\"text/plain\">" + previousInvoiceHash + "</cbc:EmbeddedDocumentBinaryObject>\n" +
                "        </cac:Attachment>\n" +
                "    </cac:AdditionalDocumentReference>\n" +
                "    <cac:Signature>\n" +
                "        <cbc:ID>urn:oasis:names:specification:ubl:signature:Invoice</cbc:ID>\n" +
                "        <cbc:SignatureMethod>urn:oasis:names:specification:ubl:dsig:enveloped:xades</cbc:SignatureMethod>\n" +
                "    </cac:Signature>\n" +
                "    <cac:AccountingSupplierParty>\n" +
                "        <cac:Party>\n" +
                "            <cac:PartyIdentification>\n" +
                "                <cbc:ID schemeID=\"CRN\">" + escapeXml(crn) + "</cbc:ID>\n" +
                "            </cac:PartyIdentification>\n" +
                "            <cac:PostalAddress>\n" +
                "                <cbc:StreetName>" + escapeXml(streetName) + "</cbc:StreetName>\n" +
                "                <cbc:BuildingNumber>" + escapeXml(buildingNumber) + "</cbc:BuildingNumber>\n" +
                "                <cbc:CitySubdivisionName>" + escapeXml(district) + "</cbc:CitySubdivisionName>\n" +
                "                <cbc:CityName>" + escapeXml(city) + "</cbc:CityName>\n" +
                "                <cbc:PostalZone>" + escapeXml(postalCode) + "</cbc:PostalZone>\n" +
                "                <cac:Country><cbc:IdentificationCode>SA</cbc:IdentificationCode></cac:Country>\n" +
                "            </cac:PostalAddress>\n" +
                "            <cac:PartyTaxScheme>\n" +
                "                <cbc:CompanyID>" + sellerVatNumber + "</cbc:CompanyID>\n" +
                "                <cac:TaxScheme><cbc:ID>VAT</cbc:ID></cac:TaxScheme>\n" +
                "            </cac:PartyTaxScheme>\n" +
                "            <cac:PartyLegalEntity>\n" +
                "                <cbc:RegistrationName>" + escapeXml(sellerName) + "</cbc:RegistrationName>\n" +
                "            </cac:PartyLegalEntity>\n" +
                "        </cac:Party>\n" +
                "    </cac:AccountingSupplierParty>\n" +
                buyerParty +
                paymentMeans +
                "    <cac:TaxTotal>\n" +
                "        <cbc:TaxAmount currencyID=\"SAR\">" + taxAmount + "</cbc:TaxAmount>\n" +
                "        <cac:TaxSubtotal>\n" +
                "            <cbc:TaxableAmount currencyID=\"SAR\">" + lineExtensionAmount + "</cbc:TaxableAmount>\n" +
                "            <cbc:TaxAmount currencyID=\"SAR\">" + taxAmount + "</cbc:TaxAmount>\n" +
                "            <cac:TaxCategory>\n" +
                "                <cbc:ID>S</cbc:ID>\n" +
                "                <cbc:Percent>" + vatRate + "</cbc:Percent>\n" +
                "                <cac:TaxScheme><cbc:ID>VAT</cbc:ID></cac:TaxScheme>\n" +
                "            </cac:TaxCategory>\n" +
                "        </cac:TaxSubtotal>\n" +
                "    </cac:TaxTotal>\n" +
                "    <cac:TaxTotal>\n" +
                "        <cbc:TaxAmount currencyID=\"SAR\">" + taxAmount + "</cbc:TaxAmount>\n" +
                "    </cac:TaxTotal>\n" +
                "    <cac:LegalMonetaryTotal>\n" +
                "        <cbc:LineExtensionAmount currencyID=\"SAR\">" + lineExtensionAmount + "</cbc:LineExtensionAmount>\n" +
                "        <cbc:TaxExclusiveAmount currencyID=\"SAR\">" + lineExtensionAmount + "</cbc:TaxExclusiveAmount>\n" +
                "        <cbc:TaxInclusiveAmount currencyID=\"SAR\">" + taxInclusiveAmount + "</cbc:TaxInclusiveAmount>\n" +
                "        <cbc:PayableAmount currencyID=\"SAR\">" + taxInclusiveAmount + "</cbc:PayableAmount>\n" +
                "    </cac:LegalMonetaryTotal>\n" +
                "    <cac:InvoiceLine>\n" +
                "        <cbc:ID>1</cbc:ID>\n" +
                "        <cbc:InvoicedQuantity unitCode=\"PCE\">" + quantity + "</cbc:InvoicedQuantity>\n" +
                "        <cbc:LineExtensionAmount currencyID=\"SAR\">" + lineExtensionAmount + "</cbc:LineExtensionAmount>\n" +
                "        <cac:TaxTotal>\n" +
                "            <cbc:TaxAmount currencyID=\"SAR\">" + taxAmount + "</cbc:TaxAmount>\n" +
                "            <cbc:RoundingAmount currencyID=\"SAR\">" + taxInclusiveAmount + "</cbc:RoundingAmount>\n" +
                "        </cac:TaxTotal>\n" +
                "        <cac:Item>\n" +
                "            <cbc:Name>" + escapeXml(itemName) + "</cbc:Name>\n" +
                "            <cac:ClassifiedTaxCategory>\n" +
                "                <cbc:ID>S</cbc:ID>\n" +
                "                <cbc:Percent>" + vatRate + "</cbc:Percent>\n" +
                "                <cac:TaxScheme><cbc:ID>VAT</cbc:ID></cac:TaxScheme>\n" +
                "            </cac:ClassifiedTaxCategory>\n" +
                "        </cac:Item>\n" +
                "        <cac:Price>\n" +
                "            <cbc:PriceAmount currencyID=\"SAR\">" + unitPriceExclVat.setScale(2, RoundingMode.HALF_UP) + "</cbc:PriceAmount>\n" +
                "        </cac:Price>\n" +
                "    </cac:InvoiceLine>\n" +
                "</Invoice>";
    }

    private String escapeXml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}