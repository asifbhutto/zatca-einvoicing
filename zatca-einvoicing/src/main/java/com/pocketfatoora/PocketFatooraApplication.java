package com.pocketfatoora;

import com.pocketfatoora.config.ZatcaSdkEnvironmentInitializer;
import java.security.Security;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PocketFatooraApplication {

    static {
        System.setProperty("https.protocols", "TLSv1.2");
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.insertProviderAt(new BouncyCastleProvider(), 1);
        }
    }

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(PocketFatooraApplication.class);
        app.addInitializers(new ZatcaSdkEnvironmentInitializer());
        app.run(args);
    }
}
