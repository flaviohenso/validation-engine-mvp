package com.flaviohenso.validation.integration;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * Mock <strong>in-process</strong> da API da bandeira (sem HTTP). Comportamento alinhado aos stubs em
 * {@code wiremock/mappings/}: merchant {@code MCH-INACTIVE} inativo; par
 * {@code MCH-778899} + {@code NOT_ENROLLED} sem matrícula; demais casos ativo / matriculado.
 *
 * <p>Ative com {@code SPRING_PROFILES_ACTIVE=mock-bandeira} (ou inclua o perfil na lista).
 */
@Service
@Profile("mock-bandeira")
public class MockBandeiraClient implements BandeiraClient {

    @Override
    public MerchantStatus getMerchantStatus(String merchantId) {
        boolean active = !"MCH-INACTIVE".equals(merchantId);
        return new MerchantStatus(merchantId, active);
    }

    @Override
    public ProductEnrollment getProductEnrollment(String merchantId, String productCode) {
        boolean enrolled = !("MCH-778899".equals(merchantId) && "NOT_ENROLLED".equals(productCode));
        return new ProductEnrollment(merchantId, productCode, enrolled);
    }
}
