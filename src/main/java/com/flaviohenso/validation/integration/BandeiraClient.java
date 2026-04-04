package com.flaviohenso.validation.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Porta de integração com a API da bandeira (status do estabelecimento, matrícula de produto).
 *
 * <p><strong>Implementações:</strong>
 *
 * <ul>
 *   <li>{@link RestBandeiraClient} — perfil padrão: HTTP real para {@code bandeira.base-url} (em dev,
 *       tipicamente WireMock em {@code localhost:9090}).
 *   <li>{@link MockBandeiraClient} — perfil {@code mock-bandeira}: respostas em memória, sem rede
 *       (útil quando o WireMock não está no ar).
 * </ul>
 */
public interface BandeiraClient {

    MerchantStatus getMerchantStatus(String merchantId);

    ProductEnrollment getProductEnrollment(String merchantId, String productCode);

    @JsonIgnoreProperties(ignoreUnknown = true)
    record MerchantStatus(String merchantId, boolean active) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProductEnrollment(String merchantId, String productCode, boolean enrolledForPricing) {}
}
