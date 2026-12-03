package com.buildflow.estimate.domain.estimate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@NoArgsConstructor
public class EstimateItemRequest {

    @NotBlank(message = "항목명은 필수입니다.")
    @Size(max = 200, message = "항목명은 200자 이하여야 합니다.")
    private String itemName;

    @Size(max = 100, message = "사이즈는 100자 이하여야 합니다.")
    private String size;

    @NotBlank(message = "단위는 필수입니다.")
    @Size(max = 20, message = "단위는 20자 이하여야 합니다.")
    private String unit;

    @NotNull(message = "수량은 필수입니다.")
    @Positive(message = "수량은 0보다 커야 합니다.")
    @Digits(integer = 8, fraction = 2, message = "수량은 정수 8자리·소수 2자리 이하여야 합니다.")
    private BigDecimal quantity;

    @NotNull(message = "단가는 필수입니다.")
    @PositiveOrZero(message = "단가는 0 이상이어야 합니다.")
    @Digits(integer = 13, fraction = 2, message = "단가는 정수 13자리·소수 2자리 이하여야 합니다.")
    private BigDecimal unitPrice;

    @Size(max = 200, message = "비고는 200자 이하여야 합니다.")
    private String note;
}
