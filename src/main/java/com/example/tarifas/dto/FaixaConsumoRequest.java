package com.example.tarifas.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FaixaConsumoRequest {

    @NotNull(message = "inicio é obrigatório")
    @Min(value = 0, message = "inicio deve ser >= 0")
    private Integer inicio;

    @NotNull(message = "fim é obrigatório")
    @Min(value = 0, message = "fim deve ser >= 0")
    private Integer fim;

    @NotNull(message = "valorUnitario é obrigatório")
    @DecimalMin(value = "0.0", inclusive = true, message = "valorUnitario deve ser >= 0")
    private BigDecimal valorUnitario;
}
