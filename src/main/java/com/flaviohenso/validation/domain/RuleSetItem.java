package com.flaviohenso.validation.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "rule_set_items")
@JsonIgnoreProperties({"ruleSet"})
public class RuleSetItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "rule_set_id", nullable = false)
    private RuleSet ruleSet;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "rule_definition_id", nullable = false)
    private RuleDefinition ruleDefinition;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
}
