package org.ikigaidigital.infrastructure.output.persistence;

import lombok.RequiredArgsConstructor;
import org.ikigaidigital.application.output.repository.TimeDepositRepository;
import org.ikigaidigital.domain.model.TimeDeposit;
import org.ikigaidigital.infrastructure.output.persistence.mapper.TimeDepositEntityMapper;
import org.ikigaidigital.infrastructure.output.persistence.r2dbc.TimeDepositR2dbcRepository;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Implements the write-side TimeDepositRepository port with Spring Data R2DBC.
 */
@Component
@RequiredArgsConstructor
public class TimeDepositPersistenceAdapter implements TimeDepositRepository {

    private final TimeDepositR2dbcRepository r2dbcRepository;
    private final TimeDepositEntityMapper mapper;

    @Override
    public Flux<TimeDeposit> findAllForUpdate() {
        return r2dbcRepository.findAllForUpdate().map(mapper::toDomain);
    }

    @Override
    public Mono<Void> saveAll(List<TimeDeposit> timeDeposits) {
        return r2dbcRepository.saveAll(timeDeposits.stream().map(mapper::toEntity).toList()).then();
    }
}
