package br.com.fintree.b3;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

import java.util.Optional;

@ConfigMapping(prefix = "fintree.b3")
public interface B3Config {

    @WithDefault("https://apib3i-cert.b3.com.br:2443")
    String baseUrl();

    @WithDefault("https://login.microsoftonline.com/aa5ac705-873b-4afc-a29d-f0adb89ccf5c/oauth2/v2.0/token")
    String tokenUrl();

    @WithDefault("dd91beab-0bd6-4b29-a7bf-85acb1a63113/.default")
    String scope();

    Optional<String> clientId();

    Optional<String> clientSecret();

    Optional<String> keystorePath();

    Optional<String> keystorePassword();

    Optional<String> optInUrl();
}
