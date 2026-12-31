package com.pocketfatoora.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.Iterator;
import java.util.Map;

public class ZatcaSdkEnvironmentInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Logger log = LoggerFactory.getLogger(ZatcaSdkEnvironmentInitializer.class);

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        ConfigurableEnvironment env = context.getEnvironment();
        String basePath = env.getProperty("zatca.sdk.base-path", "classpath:zatca");
        String configFileRel = env.getProperty("zatca.sdk.config-file", "Configuration/config.json");
        String appsDirRel = env.getProperty("zatca.sdk.apps-dir", "Apps");

        try {
            Path sdkRootDir = resolveSdkRootDirectory(context, basePath);
            Path configJsonPath = sdkRootDir.resolve(configFileRel).normalize();
            Path appsDirPath = sdkRootDir.resolve(appsDirRel).normalize();
            Files.createDirectories(appsDirPath);

            // Rewrite relative paths inside config.json to absolute paths
            rewriteConfigJsonPaths(configJsonPath, sdkRootDir);

            // Inject environment variables into JVM (Windows + Linux compatible)
            injectEnvVariable("SDK_CONFIG", configJsonPath.toAbsolutePath().toString());
            injectEnvVariable("FATOORA_HOME", appsDirPath.toAbsolutePath().toString());

            log.info("ZATCA SDK initialized successfully. SDK_CONFIG={}", System.getenv("SDK_CONFIG"));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize ZATCA SDK environment", e);
        }
    }

    private Path resolveSdkRootDirectory(ConfigurableApplicationContext context, String basePath) throws IOException {
        Resource rootResource = context.getResource(basePath);

        // 1. Development (Eclipse / local filesystem)
        if (rootResource.exists() && rootResource.isFile()) {
            return rootResource.getFile().toPath().toAbsolutePath().normalize();
        }

        // 2. Production (Packaged JAR) -> Extract to persistent temp directory
        Path targetDir = Paths.get(System.getProperty("java.io.tmpdir"), "pocketfatoora-zatca-sdk");
        Files.createDirectories(targetDir);

        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver(context.getClassLoader());
        Resource[] resources = resolver.getResources("classpath*:zatca/**");

        for (Resource resource : resources) {
            if (!resource.isReadable()) continue;

            String urlStr = resource.getURL().toString();
            int idx = urlStr.indexOf("zatca/");
            if (idx == -1) continue;

            String relativePath = urlStr.substring(idx + "zatca/".length());
            if (relativePath.isEmpty() || relativePath.endsWith("/")) continue;

            Path destFile = targetDir.resolve(relativePath).normalize();
            Files.createDirectories(destFile.getParent());

            try (InputStream is = resource.getInputStream()) {
                Files.copy(is, destFile, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        return targetDir;
    }

    private void rewriteConfigJsonPaths(Path configJsonPath, Path sdkRootDir) throws IOException {
        File configFile = configJsonPath.toFile();
        if (!configFile.exists()) {
            throw new IOException("ZATCA config.json not found at: " + configJsonPath);
        }

        ObjectMapper mapper = new ObjectMapper();
        JsonNode tree = mapper.readTree(configFile);
        if (tree instanceof ObjectNode) {
            ObjectNode rootNode = (ObjectNode) tree;
            boolean modified = false;
            Iterator<Map.Entry<String, JsonNode>> fields = rootNode.fields();

            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                String val = entry.getValue().asText();
                if (val != null && (val.contains("Data/") || val.contains("Data\\") || val.contains("Configuration/") || val.contains("Configuration\\"))) {
                    String cleanRel = val.replace("\\", "/");
                    int dataIdx = cleanRel.indexOf("Data/");
                    int cfgIdx = cleanRel.indexOf("Configuration/");
                    String subPath = dataIdx != -1 ? cleanRel.substring(dataIdx)
                            : (cfgIdx != -1 ? cleanRel.substring(cfgIdx) : cleanRel);

                    Path resolved = sdkRootDir.resolve(subPath).normalize();
                    rootNode.put(entry.getKey(), resolved.toAbsolutePath().toString());
                    modified = true;
                }
            }

            if (modified) {
                mapper.writerWithDefaultPrettyPrinter().writeValue(configFile, rootNode);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void injectEnvVariable(String key, String value) throws Exception {
        // 1. Update System.getenv() unmodifiable map
        Map<String, String> env = System.getenv();
        Field mField = env.getClass().getDeclaredField("m");
        mField.setAccessible(true);
        ((Map<String, String>) mField.get(env)).put(key, value);

        // 2. Update Windows ProcessEnvironment.theCaseInsensitiveEnvironment (used by System.getenv("KEY") on Windows)
        try {
            Class<?> processEnvClass = Class.forName("java.lang.ProcessEnvironment");
            Field caseInsensitiveField = processEnvClass.getDeclaredField("theCaseInsensitiveEnvironment");
            caseInsensitiveField.setAccessible(true);
            ((Map<String, String>) caseInsensitiveField.get(null)).put(key, value);
        } catch (NoSuchFieldException ignored) {
            // Linux / macOS does not have theCaseInsensitiveEnvironment
        }
    }
}
