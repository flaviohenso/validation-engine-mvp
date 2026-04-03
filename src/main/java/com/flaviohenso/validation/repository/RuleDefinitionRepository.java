package com.flaviohenso.validation.repository;

import com.flaviohenso.validation.domain.RuleDefinition;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RuleDefinitionRepository extends JpaRepository<RuleDefinition, Long> {

    Optional<RuleDefinition> findByCode(String code);

    boolean existsByCode(String code);
}
