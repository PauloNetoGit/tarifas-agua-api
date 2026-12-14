package com.example.tarifas.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TabelaTarifariaRequest {

    @NotBlank(message = "nome é obrigatório")
    private String nome;

    private LocalDateTime vigenciaInicio;

    private LocalDateTime vigenciaFim;

    @NotEmpty(message = "categorias não pode ser vazio")
    @Valid
    private List<CategoriaTarifaRequest> categorias;
}
