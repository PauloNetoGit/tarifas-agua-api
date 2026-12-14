package com.example.tarifas.dto;

import com.example.tarifas.model.CategoriaConsumidor;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CalculoResponse {
    private Long tabelaTarifariaId;
    private String tabelaTarifariaNome;
    private CategoriaConsumidor categoria;
    private Integer consumoTotal;
    private BigDecimal valorTotal;
    private List<DetalhamentoFaixaResponse> detalhamento;
}
