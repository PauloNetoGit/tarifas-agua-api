package com.example.tarifas.controller;

import com.example.tarifas.dto.TabelaTarifariaRequest;
import com.example.tarifas.dto.TabelaTarifariaResponse;
import com.example.tarifas.model.CategoriaConsumidor;
import com.example.tarifas.service.TabelaTarifariaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tabelas-tarifarias")
@RequiredArgsConstructor
public class TabelaTarifariaController {

    private final TabelaTarifariaService tabelaTarifariaService;

    @PostMapping
    public ResponseEntity<TabelaTarifariaResponse> criar(@Valid @RequestBody TabelaTarifariaRequest request) {
        TabelaTarifariaResponse response = tabelaTarifariaService.criar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Lista tabelas tarifárias.
     * - Sem parâmetro: retorna todas as tabelas cadastradas.
     * - Com ?categoria=INDUSTRIAL: retorna as tabelas ativas com as faixas da categoria informada.
     */
    @GetMapping
    public ResponseEntity<List<TabelaTarifariaResponse>> listar(
            @RequestParam(name = "categoria", required = false) CategoriaConsumidor categoria) {
        if (categoria != null) {
            return ResponseEntity.ok(tabelaTarifariaService.listarPorCategoria(categoria));
        }
        return ResponseEntity.ok(tabelaTarifariaService.listarTodas());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TabelaTarifariaResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(tabelaTarifariaService.buscarPorId(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        tabelaTarifariaService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
