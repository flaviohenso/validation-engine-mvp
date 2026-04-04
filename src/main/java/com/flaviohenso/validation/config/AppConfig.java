package com.flaviohenso.validation.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@Profile("!mock-bandeira")
@EnableConfigurationProperties(BandeiraProperties.class)
public class AppConfig {

    @Bean(name = "bandeiraRestClient")
    RestClient bandeiraRestClient(BandeiraProperties props) {
        return RestClient.builder()
                .baseUrl(props.baseUrl())
                .requestFactory(requestFactory(props))
                .build();
    }

    private static ClientHttpRequestFactory requestFactory(BandeiraProperties props) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(props.connectTimeoutMs());
        f.setReadTimeout(props.readTimeoutMs());
        return f;
    }
}
