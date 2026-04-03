package com.flaviohenso.validation.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClient;

@Service
public class BandeiraClient {

    private final RestClient restClient;

    public BandeiraClient(@Qualifier("bandeiraRestClient") RestClient bandeiraRestClient) {
        this.restClient = bandeiraRestClient;
    }

    public MerchantStatus getMerchantStatus(String merchantId) {
        try {
            return restClient
                    .get()
                    .uri("/merchants/{id}/status", merchantId)
                    .retrieve()
                    .body(MerchantStatus.class);
        } catch (RestClientResponseException e) {
            throw new BandeiraIntegrationException(
                    "Bandeira retornou HTTP " + e.getStatusCode().value(), e);
        } catch (RestClientException e) {
            throw new BandeiraIntegrationException("Falha ao consultar status do estabelecimento", e);
        }
    }

    public ProductEnrollment getProductEnrollment(String merchantId, String productCode) {
        try {
            return restClient
                    .get()
                    .uri("/merchants/{id}/products/{code}/enrollment", merchantId, productCode)
                    .retrieve()
                    .body(ProductEnrollment.class);
        } catch (RestClientResponseException e) {
            throw new BandeiraIntegrationException(
                    "Bandeira retornou HTTP " + e.getStatusCode().value(), e);
        } catch (RestClientException e) {
            throw new BandeiraIntegrationException("Falha ao consultar matrícula do produto", e);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MerchantStatus(String merchantId, boolean active) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ProductEnrollment(String merchantId, String productCode, boolean enrolledForPricing) {}
}
