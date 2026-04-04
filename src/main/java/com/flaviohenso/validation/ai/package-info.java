/**
 * Módulo de <strong>sugestão de regras assistida por LLM</strong> (Spring AI + Google Gemini / GenAI).
 *
 * <p><strong>Escopo:</strong> traduz texto em linguagem natural para um rascunho estruturado
 * ({@link com.flaviohenso.validation.ai.dto.AiRuleDraftDto}) alinhado aos {@code executor_key}
 * do motor. A <strong>validação obrigatória</strong> ocorre em
 * {@link com.flaviohenso.validation.ai.validation.RuleDraftValidator} antes de qualquer
 * persistência (o endpoint atual <strong>não grava</strong> no banco — apenas retorna preview).
 *
 * <p><strong>Desacoplamento:</strong> o fluxo {@code POST /validate} e os {@code RuleExecutor}
 * <strong>não</strong> chamam LLM. Esta camada existe só no <em>design-time</em> (admin / precificação).
 *
 * <p>Documentação detalhada: {@code docs/AI_ARCHITECTURE.md} na raiz do repositório.
 */
package com.flaviohenso.validation.ai;
