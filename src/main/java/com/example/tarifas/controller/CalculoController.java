package com.example.tarifas.controller;

import com.example.tarifas.dto.CalculoRequest;
import com.example.tarifas.dto.CalculoResponse;
import com.example.tarifas.service.TabelaTarifariaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/calculos")
@RequiredArgsConstructor
public class CalculoController {

    private final TabelaTarifariaService tabelaTarifariaService;

    @PostMapping
    public ResponseEntity<CalculoResponse> calcular(@Valid @RequestBody CalculoRequest request) {
        return ResponseEntity.ok(tabelaTarifariaService.calcular(request));
    }
}
