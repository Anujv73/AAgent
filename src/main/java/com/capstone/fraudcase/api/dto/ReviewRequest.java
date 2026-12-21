package com.capstone.fraudcase.api.dto;

import com.capstone.fraudcase.domain.enums.Disposition;
import com.capstone.fraudcase.domain.enums.RecommendedRoute;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The reviewer's final disposition — the only authoritative decision. */
public record ReviewRequest(

        @NotNull Disposition disposition,

        /** Required when disposition is MODIFIED. */
        RecommendedRoute finalRoute,

        @NotBlank @Size(max = 4000) String reason,

        @NotBlank @Size(max = 80) String reviewerRef) {
}
