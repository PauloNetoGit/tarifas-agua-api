package com.example.tarifas.dto;

import com.example.tarifas.model.CategoriaConsumidor;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoriaTarifaResponse {
    private Long id;
    private CategoriaConsumidor categoria;
    private List<FaixaConsumoResponse> faixas;
}
