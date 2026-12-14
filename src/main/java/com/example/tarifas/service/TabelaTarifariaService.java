package com.example.tarifas.service;

import com.example.tarifas.dto.*;
import com.example.tarifas.exception.BusinessException;
import com.example.tarifas.exception.NotFoundException;
import com.example.tarifas.model.CategoriaConsumidor;
import com.example.tarifas.model.CategoriaTarifa;
import com.example.tarifas.model.FaixaConsumo;
import com.example.tarifas.model.TabelaTarifaria;
import com.example.tarifas.repository.CategoriaTarifaRepository;
import com.example.tarifas.repository.TabelaTarifariaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TabelaTarifariaService {

    private final TabelaTarifariaRepository tabelaTarifariaRepository;
    private final CategoriaTarifaRepository categoriaTarifaRepository;

    @Transactional
    public TabelaTarifariaResponse criar(TabelaTarifariaRequest request) {
        validarRequestTabela(request);

        TabelaTarifaria tabela = TabelaTarifaria.builder()
                .nome(request.getNome().trim())
                .vigenciaInicio(request.getVigenciaInicio())
                .vigenciaFim(request.getVigenciaFim())
                .ativa(true)
                .build();

        for (CategoriaTarifaRequest categoriaReq : request.getCategorias()) {
            CategoriaTarifa categoria = CategoriaTarifa.builder()
                    .categoria(categoriaReq.getCategoria())
                    .build();

            // ordena por inicio para persistência consistente
            List<FaixaConsumoRequest> faixasOrdenadas = categoriaReq.getFaixas().stream()
                    .sorted(Comparator.comparing(FaixaConsumoRequest::getInicio))
                    .toList();

            for (FaixaConsumoRequest faixaReq : faixasOrdenadas) {
                FaixaConsumo faixa = FaixaConsumo.builder()
                        .inicio(faixaReq.getInicio())
                        .fim(faixaReq.getFim())
                        .valorUnitario(faixaReq.getValorUnitario())
                        .build();
                categoria.addFaixa(faixa);
            }
            tabela.addCategoria(categoria);
        }

        TabelaTarifaria salva = tabelaTarifariaRepository.save(tabela);
        return toResponse(salva);
    }

    @Transactional(readOnly = true)
    public List<TabelaTarifariaResponse> listarTodas() {
        return tabelaTarifariaRepository.findAll().stream()
                .sorted(Comparator.comparing(TabelaTarifaria::getCriadaEm, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TabelaTarifariaResponse> listarPorCategoria(CategoriaConsumidor categoria) {
        // retorna tabelas ativas que possuem a categoria, com apenas a categoria solicitada (e suas faixas)
        List<CategoriaTarifa> categorias = categoriaTarifaRepository.findAllAtivasByCategoriaWithFaixas(categoria);
        // Agrupa por tabela preservando ordem (mais recente primeiro pela query)
        Map<Long, TabelaTarifariaResponse> mapa = new LinkedHashMap<>();
        for (CategoriaTarifa ct : categorias) {
            TabelaTarifaria t = ct.getTabelaTarifaria();
            TabelaTarifariaResponse resp = mapa.computeIfAbsent(t.getId(), id -> TabelaTarifariaResponse.builder()
                    .id(t.getId())
                    .nome(t.getNome())
                    .vigenciaInicio(t.getVigenciaInicio())
                    .vigenciaFim(t.getVigenciaFim())
                    .ativa(t.isAtiva())
                    .criadaEm(t.getCriadaEm())
                    .categorias(new ArrayList<>())
                    .build());
            resp.getCategorias().add(toCategoriaResponse(ct));
        }
        return new ArrayList<>(mapa.values());
    }

    @Transactional
    public void excluir(Long id) {
        TabelaTarifaria tabela = tabelaTarifariaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Tabela tarifária não encontrada: " + id));
        // Soft delete para impedir uso futuro em cálculos e preservar histórico
        if (!tabela.isAtiva()) {
            throw new BusinessException("Tabela tarifária já está excluída/inativa: " + id);
        }
        tabela.setAtiva(false);
        tabelaTarifariaRepository.save(tabela);
    }

    @Transactional(readOnly = true)
    public TabelaTarifariaResponse buscarPorId(Long id) {
        TabelaTarifaria tabela = tabelaTarifariaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Tabela tarifária não encontrada: " + id));
        return toResponse(tabela);
    }

    @Transactional(readOnly = true)
    public CalculoResponse calcular(CalculoRequest request) {
        TabelaTarifaria tabela = resolverTabelaParaCalculo(request.getTabelaTarifariaId());

        CategoriaTarifa categoriaTarifa = categoriaTarifaRepository
                .findByTabelaIdAndCategoriaWithFaixas(tabela.getId(), request.getCategoria())
                .orElseThrow(() -> new NotFoundException(
                        "Categoria " + request.getCategoria() + " não encontrada na tabela tarifária " + tabela.getId()));

        List<FaixaConsumo> faixas = categoriaTarifa.getFaixas().stream()
                .sorted(Comparator.comparing(FaixaConsumo::getInicio))
                .toList();

        validarFaixas(faixas, request.getCategoria().name());

        int consumo = request.getConsumo();
        if (consumo == 0) {
            return CalculoResponse.builder()
                    .tabelaTarifariaId(tabela.getId())
                    .tabelaTarifariaNome(tabela.getNome())
                    .categoria(request.getCategoria())
                    .consumoTotal(0)
                    .valorTotal(BigDecimal.ZERO)
                    .detalhamento(List.of())
                    .build();
        }

        validarCoberturaConsumo(faixas, consumo, request.getCategoria().name());

        List<DetalhamentoFaixaResponse> detalhamento = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (FaixaConsumo faixa : faixas) {
            int inicio = faixa.getInicio();
            int fim = faixa.getFim();

            // Convenção compatível com o exemplo do enunciado:
            // Faixa 0-10 cobre 10 m³ (1..10), faixa 11-20 cobre os próximos 10 m³ etc.
            // Logo, m3Cobrados = min(consumo, fim) - limiteInferiorJaCobravel
            // onde limiteInferiorJaCobravel = 0 para a faixa que inicia em 0, senão (inicio - 1).
            int jaCobertoAte = (inicio == 0) ? 0 : (inicio - 1);
            int upperBound = Math.min(consumo, fim);
            int m3Cobrados = upperBound - jaCobertoAte;
            if (m3Cobrados <= 0) {
                continue;
            }

            BigDecimal subtotal = faixa.getValorUnitario().multiply(BigDecimal.valueOf(m3Cobrados));
            total = total.add(subtotal);

            detalhamento.add(DetalhamentoFaixaResponse.builder()
                    .faixa(FaixaIntervaloResponse.builder()
                            .inicio(inicio)
                            .fim(fim)
                            .build())
                    .m3Cobrados(m3Cobrados)
                    .valorUnitario(faixa.getValorUnitario())
                    .subtotal(subtotal)
                    .build());

            if (upperBound >= consumo) {
                break;
            }
        }

        return CalculoResponse.builder()
                .tabelaTarifariaId(tabela.getId())
                .tabelaTarifariaNome(tabela.getNome())
                .categoria(request.getCategoria())
                .consumoTotal(consumo)
                .valorTotal(total)
                .detalhamento(detalhamento)
                .build();
    }

    private TabelaTarifaria resolverTabelaParaCalculo(Long tabelaId) {
        if (tabelaId != null) {
            TabelaTarifaria tabela = tabelaTarifariaRepository.findById(tabelaId)
                    .orElseThrow(() -> new NotFoundException("Tabela tarifária não encontrada: " + tabelaId));
            if (!tabela.isAtiva()) {
                throw new BusinessException("Tabela tarifária " + tabelaId + " está inativa/excluída e não pode ser usada para cálculo");
            }
            return tabela;
        }
        return tabelaTarifariaRepository.findFirstByAtivaTrueOrderByCriadaEmDesc()
                .orElseThrow(() -> new NotFoundException("Nenhuma tabela tarifária ativa encontrada"));
    }

    private void validarRequestTabela(TabelaTarifariaRequest request) {
        if (request.getVigenciaInicio() != null && request.getVigenciaFim() != null
                && request.getVigenciaFim().isBefore(request.getVigenciaInicio())) {
            throw new BusinessException("vigenciaFim não pode ser anterior a vigenciaInicio");
        }

        Set<CategoriaConsumidor> categoriasVistas = new HashSet<>();
        for (CategoriaTarifaRequest catReq : request.getCategorias()) {
            if (!categoriasVistas.add(catReq.getCategoria())) {
                throw new BusinessException("Categoria duplicada na tabela: " + catReq.getCategoria());
            }
            validarFaixasRequest(catReq.getFaixas(), catReq.getCategoria().name());
        }

        // Garante presença das 4 categorias exigidas
        Set<CategoriaConsumidor> obrigatorias = EnumSet.allOf(CategoriaConsumidor.class);
        if (!categoriasVistas.containsAll(obrigatorias)) {
            Set<CategoriaConsumidor> faltantes = EnumSet.allOf(CategoriaConsumidor.class);
            faltantes.removeAll(categoriasVistas);
            throw new BusinessException("Tabela deve conter todas as categorias. Faltando: " + faltantes);
        }
    }

    private void validarFaixasRequest(List<FaixaConsumoRequest> faixas, String contexto) {
        if (faixas == null || faixas.isEmpty()) {
            throw new BusinessException("Categoria " + contexto + " deve possuir ao menos uma faixa");
        }

        List<FaixaConsumoRequest> ordenadas = faixas.stream()
                .sorted(Comparator.comparing(FaixaConsumoRequest::getInicio)
                        .thenComparing(FaixaConsumoRequest::getFim))
                .toList();

        for (FaixaConsumoRequest f : ordenadas) {
            if (f.getInicio() == null || f.getFim() == null) {
                throw new BusinessException("Faixa com inicio/fim nulo na categoria " + contexto);
            }
            if (f.getInicio() >= f.getFim()) {
                // permite inicio == 0 e fim == 0? não; regra diz inicio < fim
                throw new BusinessException("Faixa inválida na categoria " + contexto + ": inicio deve ser menor que fim (" + f.getInicio() + "-" + f.getFim() + ")");
            }
            if (f.getValorUnitario() == null || f.getValorUnitario().compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("Valor unitário inválido na categoria " + contexto);
            }
        }

        if (ordenadas.get(0).getInicio() != 0) {
            throw new BusinessException("A primeira faixa da categoria " + contexto + " deve iniciar em 0");
        }

        // sem sobreposição e sem lacunas (cobertura contínua)
        for (int i = 1; i < ordenadas.size(); i++) {
            FaixaConsumoRequest anterior = ordenadas.get(i - 1);
            FaixaConsumoRequest atual = ordenadas.get(i);
            int esperadoInicio = anterior.getFim() + 1;
            if (atual.getInicio() < esperadoInicio) {
                throw new BusinessException("Faixas sobrepostas na categoria " + contexto + ": "
                        + anterior.getInicio() + "-" + anterior.getFim() + " e " + atual.getInicio() + "-" + atual.getFim());
            }
            if (atual.getInicio() > esperadoInicio) {
                throw new BusinessException("Lacuna entre faixas na categoria " + contexto + ": falta cobertura entre "
                        + anterior.getFim() + " e " + atual.getInicio());
            }
        }

        // cobertura suficiente: última faixa deve ter fim alto o suficiente (aceitamos qualquer valor grande; validado no cálculo também)
        // regra de negócio pede "faixas que cubram qualquer consumo informado" - garantimos no cálculo, mas também exigimos um fim grande.
        // Para ser flexível, não forçamos um número mágico além de continuidade; a validação de cobertura ocorre no cálculo.
    }

    private void validarFaixas(List<FaixaConsumo> faixas, String contexto) {
        if (faixas == null || faixas.isEmpty()) {
            throw new BusinessException("Categoria " + contexto + " não possui faixas configuradas");
        }
        // sanity check (dados já deveriam estar válidos)
        if (faixas.get(0).getInicio() != 0) {
            throw new BusinessException("Configuração inválida: primeira faixa da categoria " + contexto + " não inicia em 0");
        }
    }

    private void validarCoberturaConsumo(List<FaixaConsumo> faixas, int consumo, String contexto) {
        int maxFim = faixas.stream().mapToInt(FaixaConsumo::getFim).max().orElse(-1);
        if (consumo > maxFim) {
            throw new BusinessException("Consumo " + consumo + " m³ excede a cobertura máxima (" + maxFim + " m³) configurada para a categoria " + contexto
                    + ". Ajuste as faixas da tabela tarifária.");
        }
    }

    private TabelaTarifariaResponse toResponse(TabelaTarifaria tabela) {
        List<CategoriaTarifaResponse> categorias = tabela.getCategorias() == null ? List.of() :
                tabela.getCategorias().stream()
                        .sorted(Comparator.comparing(c -> c.getCategoria().name()))
                        .map(this::toCategoriaResponse)
                        .toList();

        return TabelaTarifariaResponse.builder()
                .id(tabela.getId())
                .nome(tabela.getNome())
                .vigenciaInicio(tabela.getVigenciaInicio())
                .vigenciaFim(tabela.getVigenciaFim())
                .ativa(tabela.isAtiva())
                .criadaEm(tabela.getCriadaEm())
                .categorias(categorias)
                .build();
    }

    private CategoriaTarifaResponse toCategoriaResponse(CategoriaTarifa categoria) {
        List<FaixaConsumoResponse> faixas = categoria.getFaixas() == null ? List.of() :
                categoria.getFaixas().stream()
                        .sorted(Comparator.comparing(FaixaConsumo::getInicio))
                        .map(f -> FaixaConsumoResponse.builder()
                                .id(f.getId())
                                .inicio(f.getInicio())
                                .fim(f.getFim())
                                .valorUnitario(f.getValorUnitario())
                                .build())
                        .toList();

        return CategoriaTarifaResponse.builder()
                .id(categoria.getId())
                .categoria(categoria.getCategoria())
                .faixas(faixas)
                .build();
    }
}
