package com.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AccountRequestDto {
    @NotBlank private String accountNumber;
    @NotBlank private String holderName;
    @NotNull @DecimalMin("0.00") private BigDecimal initialBalance;
}
