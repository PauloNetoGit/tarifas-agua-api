package com.example.tarifas.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FaixaIntervaloResponse {
    private Integer inicio;
    private Integer fim;
}
