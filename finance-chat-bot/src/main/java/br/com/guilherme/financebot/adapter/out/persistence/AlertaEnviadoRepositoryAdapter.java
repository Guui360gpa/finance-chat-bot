package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.application.port.out.AlertaEnviadoRepository;
import br.com.guilherme.financebot.domain.valueobject.NivelAlerta;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.YearMonth;

/**
 * Adapter de saída: usa SQL direto, como o UpdateProcessadoRepositoryAdapter. A tabela é só uma
 * lista de marcas, sem id próprio, então uma entidade JPA não ajudaria.
 *
 * O mês é gravado como o dia 1 dele, porque o PostgreSQL não tem um tipo "mês".
 */
@Repository
public class AlertaEnviadoRepositoryAdapter implements AlertaEnviadoRepository {

    private static final String EXISTE = """
            SELECT EXISTS (SELECT 1 FROM alerta_enviado
                           WHERE orcamento_id = ? AND mes_referencia = ? AND nivel = ?)""";
    private static final String INSERIR = """
            INSERT INTO alerta_enviado (orcamento_id, mes_referencia, nivel) VALUES (?, ?, ?)
            ON CONFLICT (orcamento_id, mes_referencia, nivel) DO NOTHING""";
    private static final String APAGAR_TODOS = "DELETE FROM alerta_enviado WHERE orcamento_id = ?";
    private static final String APAGAR_UM = """
            DELETE FROM alerta_enviado WHERE orcamento_id = ? AND mes_referencia = ? AND nivel = ?""";

    private final JdbcTemplate jdbc;

    public AlertaEnviadoRepositoryAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean foiEnviado(Long orcamentoId, YearMonth mes, NivelAlerta nivel) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject(EXISTE, Boolean.class, orcamentoId, mes.atDay(1), nivel.percentual()));
    }

    @Override
    public void registrar(Long orcamentoId, YearMonth mes, NivelAlerta nivel) {
        jdbc.update(INSERIR, orcamentoId, mes.atDay(1), nivel.percentual());
    }

    @Override
    public void esquecer(Long orcamentoId) {
        jdbc.update(APAGAR_TODOS, orcamentoId);
    }

    @Override
    public void esquecer(Long orcamentoId, YearMonth mes, NivelAlerta nivel) {
        jdbc.update(APAGAR_UM, orcamentoId, mes.atDay(1), nivel.percentual());
    }
}
