package com.example.tarifas.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "categorias_tarifa",
        uniqueConstraints = @UniqueConstraint(name = "uk_tabela_categoria", columnNames = {"tabela_tarifaria_id", "categoria"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoriaTarifa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tabela_tarifaria_id", nullable = false)
    private TabelaTarifaria tabelaTarifaria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategoriaConsumidor categoria;

    @OneToMany(mappedBy = "categoriaTarifa", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("inicio ASC")
    @Builder.Default
    private List<FaixaConsumo> faixas = new ArrayList<>();

    public void addFaixa(FaixaConsumo faixa) {
        faixas.add(faixa);
        faixa.setCategoriaTarifa(this);
    }
}
