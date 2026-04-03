package com.flaviohenso.validation.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.flaviohenso.validation.domain.RuleDefinition;
import com.flaviohenso.validation.domain.RuleSet;
import com.flaviohenso.validation.domain.RuleSetItem;
import com.flaviohenso.validation.engine.ExecutionContext;
import com.flaviohenso.validation.engine.RuleExecutor;
import com.flaviohenso.validation.engine.RuleExecutorRegistry;
import com.flaviohenso.validation.engine.Violation;
import com.flaviohenso.validation.integration.BandeiraClient;
import com.flaviohenso.validation.repository.RuleSetRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço de orquestração da validação de payloads contra regras configuráveis no banco.
 *
 * <p><strong>Papel na arquitetura:</strong> esta classe é o ponto de entrada do “motor” no
 * fluxo síncrono HTTP. Ela não implementa a lógica de cada regra em si (isso fica nos
 * {@link RuleExecutor}), e nem persiste definições; apenas resolve qual pacote de regras vale
 * para o contexto (bandeira + operação), executa todas as regras na ordem definida no pacote e
 * agrega o resultado.
 *
 * <p><strong>Colaboradores:</strong>
 *
 * <ul>
 *   <li>{@link RuleSetRepository} — carrega o {@link RuleSet} ativo mais recentemente publicado
 *       para o par ({@code flag}, {@code operation}), já com itens e definições associadas
 *       (grafo JPA / fetch configurado no repositório).
 *   <li>{@link RuleExecutorRegistry} — mapa do {@code executorKey} persistido na
 *       {@link RuleDefinition} para a implementação Spring correspondente (ex.: {@code required},
 *       {@code numeric_range}, {@code http_merchant_active}).
 *   <li>{@link BandeiraClient} — encapsula chamadas HTTP à API da bandeira; é injetado no
 *       {@link ExecutionContext} para os executores externos usarem sem acoplamento direto ao
 *       {@code RestClient}.
 * </ul>
 *
 * <p><strong>Transação:</strong> {@code validate} é {@code @Transactional(readOnly = true)} para
 * garantir leitura consistente do pacote de regras durante o laço (snapshot do mesmo
 * {@code EntityManager}) e evitar escrita acidental no mesmo request.
 */
@Service
@RequiredArgsConstructor
public class ValidationService {

    /**
     * Logger estruturado para correlação com suporte: cada validação emite uma linha com
     * {@code traceId}, bandeira, operação, se passou e quantas violações foram coletadas.
     */
    private static final Logger log = LoggerFactory.getLogger(ValidationService.class);

    /**
     * Acesso ao catálogo de pacotes de regras; usado para localizar o conjunto ativo aplicável
     * ao contexto da requisição.
     */
    private final RuleSetRepository ruleSetRepository;

    /**
     * Registro de todos os {@link RuleExecutor} disponíveis na aplicação, indexados pela chave
     * {@link RuleDefinition#getExecutorKey()}.
     */
    private final RuleExecutorRegistry executorRegistry;

    /**
     * Cliente da API da bandeira, repassado no contexto de execução para regras do tipo
     * externo (ex.: merchant ativo, produto matriculado).
     */
    private final BandeiraClient bandeiraClient;

    /**
     * Executa a pipeline de validação completa para o payload informado.
     *
     * <p><strong>Fluxo passo a passo:</strong>
     *
     * <ol>
     *   <li><strong>{@code traceId}</strong> — gera um UUID único por chamada para rastreio em
     *       logs e resposta ao cliente; permite ligar o request a incidentes ou suporte sem
     *       expor dados internos do banco.
     *   <li><strong>Resolução do pacote</strong> — consulta o repositório pelo primeiro
     *       {@link RuleSet} com {@code flag} e {@code operation} iguais aos argumentos,
     *       {@code active == true}, ordenado por {@code publishedAt} descendente. Assim, em caso
     *       de múltiplas versões publicadas, prevalece a mais recente. Se não existir pacote,
     *       lança {@link RuleSetNotFoundException} (tratada na API como 404).
     *   <li><strong>{@link ExecutionContext}</strong> — encapsula o payload JSON (árvore
     *       {@link JsonNode}), o {@code traceId} e o {@link BandeiraClient}. O mesmo contexto é
     *       passado a todos os executores, de modo que regras vejam o mesmo documento e possam
     *       reutilizar o cliente HTTP sem nova injeção por regra.
     *   <li><strong>Acúmulo de violações</strong> — percorre {@link RuleSet#getItems()} na
     *       ordem persistida ({@code sortOrder} no vínculo pacote–definição). Para cada item:
     *       obtém a {@link RuleDefinition}, resolve o {@link RuleExecutor} pela
     *       {@code executorKey} e chama {@link RuleExecutor#execute}. O retorno (lista de
     *       {@link Violation}) é sempre acrescentado à lista global — ou seja, <strong>todas
     *       as regras são avaliadas</strong>, mesmo após a primeira falha (não há “fail-fast”
     *       que interrompa o laço).
     *   <li><strong>Resultado</strong> — {@code valid} é {@code true} somente se não houver
     *       nenhuma violação. Em seguida registra {@code log.info} com métricas resumidas e
     *       devolve {@link ValidationResult}.
     * </ol>
     *
     * @param flag      identificador da bandeira (ex.: {@code VISA}), usado na chave de lookup
     *                  do pacote ativo
     * @param operation tipo de operação de negócio (ex.: {@code UPDATE_FEE}), segunda dimensão
     *                  do lookup
     * @param payload   corpo JSON a validar; já deserializado como {@link JsonNode} para os
     *                  executores acessarem campos por nome sem um DTO fixo por tipo de mensagem
     * @return registro imutável com traceId, flag de sucesso e lista de violações (vazia se válido)
     * @throws RuleSetNotFoundException se não houver {@link RuleSet} ativo para o par
     *                                  {@code flag} + {@code operation}
     * @throws IllegalStateException    se alguma definição referenciar um {@code executorKey}
     *                                  não registrado (erro de configuração / deploy)
     */
    @Transactional(readOnly = true)
    public ValidationResult validate(String flag, String operation, JsonNode payload) {
        String traceId = UUID.randomUUID().toString();
        RuleSet ruleSet = ruleSetRepository
                .findFirstByFlagAndOperationAndActiveTrueOrderByPublishedAtDesc(flag, operation)
                .orElseThrow(() -> new RuleSetNotFoundException(flag, operation));

        ExecutionContext ctx = new ExecutionContext(payload, traceId, bandeiraClient);
        List<Violation> violations = new ArrayList<>();
        for (RuleSetItem item : ruleSet.getItems()) {
            RuleDefinition def = item.getRuleDefinition();
            RuleExecutor executor = executorRegistry.get(def.getExecutorKey());
            violations.addAll(executor.execute(def, ctx));
        }

        boolean valid = violations.isEmpty();
        log.info("validation traceId={} flag={} operation={} valid={} violations={}",
                traceId, flag, operation, valid, violations.size());

        return new ValidationResult(traceId, valid, violations);
    }

    /**
     * Resultado agregado de uma execução do serviço de validação.
     *
     * @param traceId    identificador único da execução, para correlação cliente–logs–suporte
     * @param valid      {@code true} se nenhuma regra produziu violação
     * @param violations lista imutável em espírito de uso (o record expõe a lista como recebida;
     *                   chamadores não devem modificá-la); cada entrada traz {@code ruleCode}
     *                   (código da regra no catálogo) e mensagem amigável configurada na definição
     */
    public record ValidationResult(String traceId, boolean valid, List<Violation> violations) {}
}
