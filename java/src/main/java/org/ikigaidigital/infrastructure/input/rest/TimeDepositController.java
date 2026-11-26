package org.ikigaidigital.infrastructure.input.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.ikigaidigital.application.input.command.UpdateAllBalances;
import org.ikigaidigital.application.input.commandhandler.UpdateAllBalancesHandler;
import org.ikigaidigital.application.input.query.GetAllTimeDeposits;
import org.ikigaidigital.application.input.queryhandler.GetAllTimeDepositsHandler;
import org.ikigaidigital.infrastructure.input.rest.dto.TimeDepositResponse;
import org.ikigaidigital.infrastructure.input.rest.mapper.TimeDepositResponseMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The two API endpoints required by the kata.
 */
@RestController
@RequestMapping("/api/time-deposits")
@RequiredArgsConstructor
@Tag(name = "Time deposits")
public class TimeDepositController {

    private final UpdateAllBalancesHandler updateAllBalancesHandler;
    private final GetAllTimeDepositsHandler getAllTimeDepositsHandler;
    private final TimeDepositResponseMapper mapper;

    /**
     * Retrieves all time deposits, each with its withdrawals.
     */
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "getAllTimeDeposits",
            summary = "Retrieve all time deposits",
            description = "Returns all time deposits ordered by id, each with its withdrawals ordered by id. "
                    + "A deposit without withdrawals has an empty list.")
    @ApiResponse(responseCode = "200", description = "All time deposits",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    array = @ArraySchema(schema = @Schema(implementation = TimeDepositResponse.class))))
    public Flux<TimeDepositResponse> getAllTimeDeposits() {
        return getAllTimeDepositsHandler.handle(new GetAllTimeDeposits())
                .map(mapper::toResponse);
    }

    /**
     * Applies one month of interest to the balances of all time deposits.
     * POST, because the call is not idempotent: every call adds interest again.
     */
    @PostMapping("/update-balances")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            operationId = "updateAllBalances",
            summary = "Apply one month of interest to all time deposits",
            description = "Adds one month of interest to the balance of every time deposit, based on its plan type "
                    + "and days. Not idempotent: every call applies interest again. Concurrent calls are "
                    + "serialized, so no update is lost. No request body.")
    @ApiResponse(responseCode = "204", description = "Balances updated")
    public Mono<Void> updateAllBalances() {
        return updateAllBalancesHandler.handle(new UpdateAllBalances());
    }
}
