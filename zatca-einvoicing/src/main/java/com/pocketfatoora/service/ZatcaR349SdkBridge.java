package com.pocketfatoora.service;

import com.zatca.sdk.dto.ApplicationPropertyDto;
import com.zatca.sdk.service.CsrGenerationService;
import com.zatca.sdk.service.InvoiceRequestGenerationService;
import com.zatca.sdk.service.InvoiceSigningService;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

@Service
public class ZatcaR349SdkBridge {

    private final CsrGenerationService csrGenerationService = new CsrGenerationService();
    private final InvoiceSigningService invoiceSigningService = new InvoiceSigningService();
    private final InvoiceRequestGenerationService invoiceRequestGenerationService = new InvoiceRequestGenerationService();

    private static final String SDK_CERT_PATH = "Data/Certificates/cert.pem";
    private static final String SDK_KEY_PATH = "Data/Certificates/ec-secp256k1-priv-key.pem";

    public void prepareSdkCertificates(String base64Token, String privateKeyPem) throws Exception {
        Path sdkRoot = resolveSdkRoot();
        Path certPath = sdkRoot.resolve(SDK_CERT_PATH);
        Path keyPath = sdkRoot.resolve(SDK_KEY_PATH);

        Files.createDirectories(certPath.getParent());
        Files.createDirectories(keyPath.getParent());

        String certContent = new String(Base64.getDecoder().decode(base64Token), StandardCharsets.UTF_8)
                .replace("-----BEGIN CERTIFICATE-----", "")
                .replace("-----END CERTIFICATE-----", "")
                .replaceAll("\\s+", "");

        String cleanKey = privateKeyPem
                .replace("-----BEGIN EC PRIVATE KEY-----", "")
                .replace("-----END EC PRIVATE KEY-----", "")
                .replaceAll("\\s+", "");

        Files.write(certPath, certContent.getBytes(StandardCharsets.UTF_8));
        Files.write(keyPath, cleanKey.getBytes(StandardCharsets.UTF_8));
    }

    private Path resolveSdkRoot() {
        Path candidate = Paths.get("zatca-einvoicing-sdk-Java-238-R3.4.9");
        if (Files.exists(candidate)) return candidate;
        return Paths.get(".");
    }

    public Map<String, String> generateCsrAndKey(
            String commonName, String serialNumber, String vatNumber,
            String branchName, String orgName,
            boolean isSandbox, boolean isSimulation
    ) throws Exception {
        Path tempDir = Files.createTempDirectory("zatca-csr-");
        try {
            Path configFile = tempDir.resolve("csr-config.properties");
            Path privateKeyFile = tempDir.resolve("private-key.pem");
            Path csrFile = tempDir.resolve("taxpayer.csr");

            String props = "csr.common.name=" + commonName + "\n" +
                    "csr.serial.number=" + serialNumber + "\n" +
                    "csr.organization.identifier=" + vatNumber + "\n" +
                    "csr.organization.unit.name=" + branchName + "\n" +
                    "csr.organization.name=" + orgName + "\n" +
                    "csr.country.name=SA\n" +
                    "csr.invoice.type=1100\n" +
                    "csr.location.address=Riyadh\n" +
                    "csr.industry.business.category=Retail\n";

            Files.write(configFile, props.getBytes(StandardCharsets.UTF_8));

            ApplicationPropertyDto dto = new ApplicationPropertyDto(
                    true, configFile.toAbsolutePath().toString(),
                    privateKeyFile.toAbsolutePath().toString(), true,
                    csrFile.toAbsolutePath().toString(), isSandbox, isSimulation
            );

            csrGenerationService.generate(dto);

            Map<String, String> result = new HashMap<>();
            result.put("csr", new String(Files.readAllBytes(csrFile), StandardCharsets.UTF_8).trim());
            result.put("privateKey", new String(Files.readAllBytes(privateKeyFile), StandardCharsets.UTF_8).trim());
            return result;
        } finally {
            deleteDirectory(tempDir);
        }
    }

    public Map<String, String> signAndBuildRequest(String rawXml) throws Exception {
        Path tempDir = Files.createTempDirectory("zatca-sign-");
        try {
            Path inputXml = tempDir.resolve("input.xml");
            Path signedXml = tempDir.resolve("signed.xml");
            Path requestJson = tempDir.resolve("request.json");

            Files.write(inputXml, rawXml.getBytes(StandardCharsets.UTF_8));

            ApplicationPropertyDto dto = new ApplicationPropertyDto(
                    true, inputXml.toAbsolutePath().toString(),
                    requestJson.toAbsolutePath().toString(), true,
                    signedXml.toAbsolutePath().toString()
            );

            invoiceSigningService.generate(dto);
            invoiceRequestGenerationService.generate(dto);

            Map<String, String> result = new HashMap<>();
            result.put("signedXml", new String(Files.readAllBytes(signedXml), StandardCharsets.UTF_8));
            result.put("apiRequestJson", new String(Files.readAllBytes(requestJson), StandardCharsets.UTF_8));
            return result;
        } finally {
            deleteDirectory(tempDir);
        }
    }

    private void deleteDirectory(Path path) {
        try (Stream<Path> walk = Files.walk(path)) {
            walk.sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
        } catch (Exception ignored) {}
    }
}