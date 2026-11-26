package org.ikigaidigital.infrastructure.output.persistence.mapper;

import org.ikigaidigital.domain.model.TimeDeposit;
import org.ikigaidigital.infrastructure.output.persistence.entity.TimeDepositEntity;
import org.mapstruct.Mapper;

/**
 * Maps between the domain TimeDeposit and its table row.
 * balance: Double (domain) <-> BigDecimal (NUMERIC column), via MapStruct's built-in conversion.
 */
@Mapper(componentModel = "spring")
public interface TimeDepositEntityMapper {

    TimeDeposit toDomain(TimeDepositEntity entity);

    TimeDepositEntity toEntity(TimeDeposit timeDeposit);
}
