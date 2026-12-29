package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.application.port.out.RelatorioEnviadoRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.YearMonth;

/** Adapter de saída: SQL direto e o mês gravado como o dia 1 dele, como no AlertaEnviadoRepositoryAdapter. */
@Repository
public class RelatorioEnviadoRepositoryAdapter implements RelatorioEnviadoRepository {

    private static final String EXISTE = """
            SELECT EXISTS (SELECT 1 FROM relatorio_enviado WHERE usuario_id = ? AND mes_referencia = ?)""";
    private static final String INSERIR = """
            INSERT INTO relatorio_enviado (usuario_id, mes_referencia) VALUES (?, ?)
            ON CONFLICT (usuario_id, mes_referencia) DO NOTHING""";

    private final JdbcTemplate jdbc;

    public RelatorioEnviadoRepositoryAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean foiEnviado(Long usuarioId, YearMonth mes) {
        return Boolean.TRUE.equals(jdbc.queryForObject(EXISTE, Boolean.class, usuarioId, mes.atDay(1)));
    }

    @Override
    public void registrar(Long usuarioId, YearMonth mes) {
        jdbc.update(INSERIR, usuarioId, mes.atDay(1));
    }
}
