package com.example.tarifas.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TabelaTarifariaResponse {
    private Long id;
    private String nome;
    private LocalDateTime vigenciaInicio;
    private LocalDateTime vigenciaFim;
    private boolean ativa;
    private LocalDateTime criadaEm;
    private List<CategoriaTarifaResponse> categorias;
}
