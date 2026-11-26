package org.ikigaidigital.infrastructure.output.persistence.mapper;

import org.ikigaidigital.domain.model.TimeDeposit;
import org.ikigaidigital.infrastructure.output.persistence.entity.TimeDepositEntity;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class TimeDepositEntityMapperTest {

    private final TimeDepositEntityMapper mapper = Mappers.getMapper(TimeDepositEntityMapper.class);

    @Test
    void mapsEntityToDomain() {
        TimeDeposit domain = mapper.toDomain(new TimeDepositEntity(1, "basic", 45, new BigDecimal("1235595.81")));

        assertThat(domain.getId()).isEqualTo(1);
        assertThat(domain.getPlanType()).isEqualTo("basic");
        assertThat(domain.getBalance()).isEqualTo(1235595.81);
        assertThat(domain.getDays()).isEqualTo(45);
    }

    @Test
    void mapsDomainToEntityWithoutLosingBalancePrecision() {
        TimeDepositEntity entity = mapper.toEntity(new TimeDeposit(1, "premium", 1235595.81, 46));

        assertThat(entity).isEqualTo(new TimeDepositEntity(1, "premium", 46, new BigDecimal("1235595.81")));
    }
}
