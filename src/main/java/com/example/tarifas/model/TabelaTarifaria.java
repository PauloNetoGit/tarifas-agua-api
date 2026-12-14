package com.example.tarifas.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tabelas_tarifarias")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TabelaTarifaria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(name = "vigencia_inicio")
    private LocalDateTime vigenciaInicio;

    @Column(name = "vigencia_fim")
    private LocalDateTime vigenciaFim;

    @Column(nullable = false)
    private boolean ativa = true;

    @Column(name = "criada_em", nullable = false, updatable = false)
    private LocalDateTime criadaEm;

    @OneToMany(mappedBy = "tabelaTarifaria", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<CategoriaTarifa> categorias = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        this.criadaEm = LocalDateTime.now();
        if (this.ativa == false && this.criadaEm != null) {
            // keep as is
        }
        // default ativa true when not explicitly set via builder is handled by field default
    }

    public void addCategoria(CategoriaTarifa categoria) {
        categorias.add(categoria);
        categoria.setTabelaTarifaria(this);
    }
}
