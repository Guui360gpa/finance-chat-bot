package br.com.guilherme.financebot.domain.valueobject;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Optional;

/** Os pontos do orçamento em que o usuário é avisado. */
public enum NivelAlerta {

    ATENCAO(80),
    LIMITE(100);

    private final int percentual;

    NivelAlerta(int percentual) {
        this.percentual = percentual;
    }

    /** O mesmo número que vai para a coluna alerta_enviado.nivel. */
    public int percentual() {
        return percentual;
    }

    /** O nível mais alto já alcançado: com 120%, só LIMITE, e não os dois. Vazio abaixo do primeiro. */
    public static Optional<NivelAlerta> alcancadoCom(long percentualConsumido) {
        return Arrays.stream(values())
                .filter(nivel -> percentualConsumido >= nivel.percentual)
                .max(Comparator.comparingInt(NivelAlerta::percentual));
    }
}
