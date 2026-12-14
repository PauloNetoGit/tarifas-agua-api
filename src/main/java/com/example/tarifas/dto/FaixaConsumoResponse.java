package com.example.tarifas.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FaixaConsumoResponse {
    private Long id;
    private Integer inicio;
    private Integer fim;
    private BigDecimal valorUnitario;
}
