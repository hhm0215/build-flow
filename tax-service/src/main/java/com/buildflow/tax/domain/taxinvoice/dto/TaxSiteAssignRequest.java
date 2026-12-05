package com.buildflow.tax.domain.taxinvoice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class TaxSiteAssignRequest {
    @NotNull(message = "현장 ID는 필수입니다.")
    @Positive(message = "현장 ID는 양수여야 합니다.")
    private Long siteId;
}
