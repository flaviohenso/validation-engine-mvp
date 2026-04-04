package com.flaviohenso.validation.integration;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Service
@Profile("!mock-bandeira")
public class RestBandeiraClient implements BandeiraClient {

    private final RestClient restClient;

    public RestBandeiraClient(@Qualifier("bandeiraRestClient") RestClient bandeiraRestClient) {
        this.restClient = bandeiraRestClient;
    }

    @Override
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

    @Override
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
}
