package org.ikigaidigital.infrastructure.output.persistence.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;

/**
 * Row of the README's {@code timeDeposits} table (named {@code time_deposits} in Postgres).
 * A non-null id makes Spring Data treat save() as an UPDATE.
 */
@Table("time_deposits")
public record TimeDepositEntity(
        @Id Integer id,
        @Column("plan_type") String planType,
        @Column("days") Integer days,
        @Column("balance") BigDecimal balance
) {
}
