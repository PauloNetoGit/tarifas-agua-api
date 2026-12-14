package com.example.tarifas.dto;

import com.example.tarifas.model.CategoriaConsumidor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoriaTarifaRequest {

    @NotNull(message = "categoria é obrigatória")
    private CategoriaConsumidor categoria;

    @NotEmpty(message = "faixas não pode ser vazio")
    @Valid
    private List<FaixaConsumoRequest> faixas;
}
