package br.com.portalcolaborador.identidade.kafka;

import java.sql.*;
import java.util.*;
import org.springframework.dao.*;
import br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException;

public final class ClassificacaoFalhas {
    private ClassificacaoFalhas() { }
    public static FalhaConsumo classificar(Throwable failure) {
        var seen=Collections.newSetFromMap(new IdentityHashMap<Throwable,Boolean>());
        for(Throwable cause=failure;cause!=null && seen.size()<32 && seen.add(cause);cause=cause.getCause()) {
            if(cause instanceof FalhaConsumo safe) { return safe; }
            if(cause instanceof IntegridadeEventoException integrity) {
                return new FalhaConsumo(FalhaConsumo.Tipo.PERMANENTE,integrity.getMotivo().name());
            }
            if(cause instanceof TransientDataAccessException || cause instanceof RecoverableDataAccessException
                    || cause instanceof SQLTransientException || cause instanceof SQLRecoverableException) {
                return new FalhaConsumo(FalhaConsumo.Tipo.TRANSITORIA,"PERSISTENCIA_TEMPORARIA");
            }
            if(cause instanceof SQLException sql && sql.getSQLState()!=null
                    && (sql.getSQLState().startsWith("08") || Set.of("40001","40P01","55P03","57014").contains(sql.getSQLState()))) {
                return new FalhaConsumo(FalhaConsumo.Tipo.TRANSITORIA,"PERSISTENCIA_TEMPORARIA");
            }
        }
        if(failure instanceof DataIntegrityViolationException) {
            return new FalhaConsumo(FalhaConsumo.Tipo.PERMANENTE,"PERSISTENCIA_FALHOU");
        }
        return new FalhaConsumo(FalhaConsumo.Tipo.DESCONHECIDA,"FALHA_DESCONHECIDA");
    }
}
