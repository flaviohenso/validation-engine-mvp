package com.flaviohenso.validation.repository;

import com.flaviohenso.validation.domain.RuleSet;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RuleSetRepository extends JpaRepository<RuleSet, Long> {

    @EntityGraph(attributePaths = {"items", "items.ruleDefinition"})
    Optional<RuleSet> findFirstByFlagAndOperationAndActiveTrueOrderByPublishedAtDesc(
            String flag, String operation);

    @Query(
            """
            select distinct rs from RuleSet rs
            left join fetch rs.items i
            left join fetch i.ruleDefinition
            """)
    List<RuleSet> findAllFetched();
}
