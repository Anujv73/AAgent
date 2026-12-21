package com.capstone.fraudcase.api.dto;

import com.capstone.fraudcase.domain.enums.AccountAgeBand;
import com.capstone.fraudcase.domain.enums.CaseChannel;
import com.capstone.fraudcase.domain.enums.ClaimedIssue;
import com.capstone.fraudcase.domain.enums.TransactionChannel;
import com.capstone.fraudcase.domain.enums.TransactionStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Case intake contract. Only masked/tokenised identifiers are accepted;
 * the server generates the caseId.
 */
public record CreateCaseRequest(

        @NotNull CaseChannel channel,

        Instant reportedAt,

        @NotBlank @Size(max = 4000) String statement,

        @NotBlank @Pattern(regexp = "^[A-Z0-9][A-Z0-9\\-_]{2,40}$",
                message = "customerRef must be a masked/tokenised reference like CUST-9F2A")
        String customerRef,

        @NotNull AccountAgeBand accountAgeBand,

        boolean customerPresent,

        @NotEmpty @Valid List<TransactionInput> transactions,

        @NotNull @Valid ClaimInput claim,

        @AssertTrue(message = "consentToInvestigate must be true for investigation to proceed")
        boolean consentToInvestigate,

        @Size(max = 2000) String attachmentsMetadata) {

    public record TransactionInput(

            @NotBlank @Pattern(regexp = "^[A-Z0-9][A-Z0-9\\-_]{2,40}$",
                    message = "transactionId must be a masked reference like TXN-801")
            String transactionId,

            Instant timestamp,

            @NotNull @Positive BigDecimal amount,

            @NotBlank @Pattern(regexp = "USD|EUR|GBP", message = "allowed currencies: USD, EUR, GBP")
            String currency,

            @NotBlank String merchant,

            @NotNull TransactionChannel channel,

            @NotNull TransactionStatus status) {
    }

    public record ClaimInput(

            @NotNull Boolean recognisesMerchant,

            @NotNull Boolean cardPossession,

            @NotNull ClaimedIssue claimedIssue,

            @Size(max = 500) String contactOutcome,

            @Size(max = 2000) String note) {
    }
}
