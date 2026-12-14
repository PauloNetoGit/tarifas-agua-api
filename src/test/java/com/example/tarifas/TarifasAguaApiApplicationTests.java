package com.example.tarifas;

import com.example.tarifas.dto.*;
import com.example.tarifas.model.CategoriaConsumidor;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class TarifasAguaApiApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveCriarTabelaECalcularValorProgressivo() throws Exception {
        TabelaTarifariaRequest request = buildTabelaValida("Tabela Teste");

        MvcResult createResult = mockMvc.perform(post("/api/tabelas-tarifarias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.categorias", hasSize(4)))
                .andReturn();

        CalculoRequest calculo = CalculoRequest.builder()
                .categoria(CategoriaConsumidor.INDUSTRIAL)
                .consumo(18)
                .build();

        mockMvc.perform(post("/api/calculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(calculo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoria").value("INDUSTRIAL"))
                .andExpect(jsonPath("$.consumoTotal").value(18))
                .andExpect(jsonPath("$.valorTotal").value(26.00))
                .andExpect(jsonPath("$.detalhamento", hasSize(2)))
                .andExpect(jsonPath("$.detalhamento[0].faixa.inicio").value(0))
                .andExpect(jsonPath("$.detalhamento[0].faixa.fim").value(10))
                .andExpect(jsonPath("$.detalhamento[0].m3Cobrados").value(10))
                .andExpect(jsonPath("$.detalhamento[0].valorUnitario").value(1.00))
                .andExpect(jsonPath("$.detalhamento[0].subtotal").value(10.00))
                .andExpect(jsonPath("$.detalhamento[1].faixa.inicio").value(11))
                .andExpect(jsonPath("$.detalhamento[1].faixa.fim").value(20))
                .andExpect(jsonPath("$.detalhamento[1].m3Cobrados").value(8))
                .andExpect(jsonPath("$.detalhamento[1].valorUnitario").value(2.00))
                .andExpect(jsonPath("$.detalhamento[1].subtotal").value(16.00));
    }

    @Test
    void deveListarPorCategoria() throws Exception {
        TabelaTarifariaRequest request = buildTabelaValida("Tabela Listagem");
        mockMvc.perform(post("/api/tabelas-tarifarias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/tabelas-tarifarias").param("categoria", "INDUSTRIAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", not(empty())))
                .andExpect(jsonPath("$[0].categorias", hasSize(1)))
                .andExpect(jsonPath("$[0].categorias[0].categoria").value("INDUSTRIAL"))
                .andExpect(jsonPath("$[0].categorias[0].faixas", not(empty())));
    }

    @Test
    void deveRejeitarFaixaComLacuna() throws Exception {
        TabelaTarifariaRequest request = buildTabelaValida("Tabela Invalida");
        // cria lacuna na categoria INDUSTRIAL (pula 11-20)
        request.getCategorias().stream()
                .filter(c -> c.getCategoria() == CategoriaConsumidor.INDUSTRIAL)
                .findFirst().orElseThrow()
                .setFaixas(List.of(
                        FaixaConsumoRequest.builder().inicio(0).fim(10).valorUnitario(new BigDecimal("1.00")).build(),
                        FaixaConsumoRequest.builder().inicio(12).fim(20).valorUnitario(new BigDecimal("2.00")).build(),
                        FaixaConsumoRequest.builder().inicio(21).fim(99999).valorUnitario(new BigDecimal("3.00")).build()
                ));

        mockMvc.perform(post("/api/tabelas-tarifarias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Lacuna")));
    }

    @Test
    void naoDeveCalcularComTabelaExcluida() throws Exception {
        TabelaTarifariaRequest request = buildTabelaValida("Tabela Excluir");
        MvcResult createResult = mockMvc.perform(post("/api/tabelas-tarifarias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        TabelaTarifariaResponse criada = objectMapper.readValue(
                createResult.getResponse().getContentAsString(), TabelaTarifariaResponse.class);

        mockMvc.perform(delete("/api/tabelas-tarifarias/{id}", criada.getId()))
                .andExpect(status().isNoContent());

        CalculoRequest calculo = CalculoRequest.builder()
                .categoria(CategoriaConsumidor.INDUSTRIAL)
                .consumo(10)
                .tabelaTarifariaId(criada.getId())
                .build();

        mockMvc.perform(post("/api/calculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(calculo)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("inativa")));
    }

    private TabelaTarifariaRequest buildTabelaValida(String nome) {
        return TabelaTarifariaRequest.builder()
                .nome(nome)
                .categorias(List.of(
                        CategoriaTarifaRequest.builder()
                                .categoria(CategoriaConsumidor.COMERCIAL)
                                .faixas(List.of(
                                        faixa(0, 10, "2.50"),
                                        faixa(11, 20, "3.50"),
                                        faixa(21, 99999, "5.00")
                                )).build(),
                        CategoriaTarifaRequest.builder()
                                .categoria(CategoriaConsumidor.INDUSTRIAL)
                                .faixas(List.of(
                                        faixa(0, 10, "1.00"),
                                        faixa(11, 20, "2.00"),
                                        faixa(21, 99999, "3.00")
                                )).build(),
                        CategoriaTarifaRequest.builder()
                                .categoria(CategoriaConsumidor.PARTICULAR)
                                .faixas(List.of(
                                        faixa(0, 10, "1.20"),
                                        faixa(11, 20, "1.80"),
                                        faixa(21, 99999, "2.40")
                                )).build(),
                        CategoriaTarifaRequest.builder()
                                .categoria(CategoriaConsumidor.PUBLICO)
                                .faixas(List.of(
                                        faixa(0, 10, "0.90"),
                                        faixa(11, 20, "1.30"),
                                        faixa(21, 99999, "1.70")
                                )).build()
                ))
                .build();
    }

    private FaixaConsumoRequest faixa(int inicio, int fim, String valor) {
        return FaixaConsumoRequest.builder()
                .inicio(inicio)
                .fim(fim)
                .valorUnitario(new BigDecimal(valor))
                .build();
    }
}
