package br.com.guilherme.financebot.domain.valueobject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Quanto do limite de um orçamento já foi gasto. */
public record ConsumoOrcamento(Dinheiro limite, Dinheiro gasto) {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    public ConsumoOrcamento {
        Objects.requireNonNull(limite, "limite não pode ser nulo");
        Objects.requireNonNull(gasto, "gasto não pode ser nulo");
        if (!limite.ehPositivo()) {
            throw new IllegalArgumentException("limite deve ser maior que zero");
        }
        if (gasto.ehNegativo()) {
            throw new IllegalArgumentException("gasto não pode ser negativo");
        }
    }

    /**
     * Percentual inteiro, sempre arredondado para BAIXO: 99,99% é 99. Arredondar para cima diria
     * "você gastou 100%" para quem ainda tem dinheiro sobrando. Pode passar de 100.
     */
    public long percentual() {
        return gasto.valor().multiply(CEM).divide(limite.valor(), 0, RoundingMode.DOWN).longValueExact();
    }

    /** Gastar o limite exato ainda é ficar dentro. Compara valores: com 100,50% o percentual() seria 100. */
    public boolean dentroDoLimite() {
        return !gasto.ehMaiorQue(limite);
    }

    /** Vazio enquanto o gasto não chegar ao primeiro nível de alerta. */
    public Optional<NivelAlerta> nivelAlcancado() {
        return NivelAlerta.alcancadoCom(percentual());
    }

    /** Os níveis de alerta que o gasto ainda não alcançou, ou que deixou de alcançar. */
    public List<NivelAlerta> niveisNaoAlcancados() {
        return NivelAlerta.naoAlcancadosCom(percentual());
    }
}
