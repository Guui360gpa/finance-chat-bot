package br.com.guilherme.financebot.domain.valueobject;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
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

    /** Este nível e os que vêm antes dele: LIMITE inclui ATENCAO. */
    public List<NivelAlerta> ateAqui() {
        return Arrays.stream(values()).filter(nivel -> nivel.percentual <= percentual).toList();
    }

    /** Os níveis que ainda não foram alcançados: com 85%, só LIMITE. */
    public static List<NivelAlerta> naoAlcancadosCom(long percentualConsumido) {
        return Arrays.stream(values()).filter(nivel -> percentualConsumido < nivel.percentual).toList();
    }

    /** O nível mais alto já alcançado: com 120%, só LIMITE, e não os dois. Vazio abaixo do primeiro. */
    public static Optional<NivelAlerta> alcancadoCom(long percentualConsumido) {
        return Arrays.stream(values())
                .filter(nivel -> percentualConsumido >= nivel.percentual)
                .max(Comparator.comparingInt(NivelAlerta::percentual));
    }
}
