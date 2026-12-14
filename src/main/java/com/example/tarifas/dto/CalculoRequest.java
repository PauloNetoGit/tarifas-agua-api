package com.example.tarifas.dto;

import com.example.tarifas.model.CategoriaConsumidor;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CalculoRequest {

    @NotNull(message = "categoria é obrigatória")
    private CategoriaConsumidor categoria;

    @NotNull(message = "consumo é obrigatório")
    @Min(value = 0, message = "consumo deve ser >= 0")
    private Integer consumo;

    /**
     * Opcional: permite calcular usando uma tabela específica.
     * Se não informado, usa a tabela ativa mais recente.
     */
    private Long tabelaTarifariaId;
}
