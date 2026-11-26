package org.ikigaidigital.infrastructure.input.rest.mapper;

import org.ikigaidigital.application.input.query.TimeDepositWithWithdrawals;
import org.ikigaidigital.domain.model.Withdrawal;
import org.ikigaidigital.infrastructure.input.rest.dto.TimeDepositResponse;
import org.ikigaidigital.infrastructure.input.rest.dto.WithdrawalResponse;
import org.mapstruct.Mapper;

/**
 * Maps the read model to the API response. Withdrawal.timeDepositId is intentionally not exposed:
 * withdrawals are already nested under their deposit.
 */
@Mapper(componentModel = "spring")
public interface TimeDepositResponseMapper {

    TimeDepositResponse toResponse(TimeDepositWithWithdrawals timeDeposit);

    WithdrawalResponse toResponse(Withdrawal withdrawal);
}
