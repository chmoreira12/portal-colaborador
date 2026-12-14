package br.com.portalcolaborador.identidade.kafka;

import java.sql.*;
import java.util.*;
import org.springframework.dao.*;
import br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException;

public final class ClassificacaoFalhas {
    private ClassificacaoFalhas() { }
    public static FalhaConsumo classificar(Throwable failure) {
        var seen=Collections.newSetFromMap(new IdentityHashMap<Throwable,Boolean>());
        var pending=new ArrayDeque<Throwable>();pending.add(failure);boolean integrityFailure=false;
        while(!pending.isEmpty() && seen.size()<32) {
            var cause=pending.removeFirst();if(!seen.add(cause)) { continue; }
            if(cause instanceof br.com.portalcolaborador.identidade.convite.RegistroConviteException) {
                return new FalhaConsumo(FalhaConsumo.Tipo.DESCONHECIDA,"REGISTRO_CONVITE_INDISPONIVEL");
            }
            if(cause instanceof DataIntegrityViolationException) { integrityFailure=true; }
            if(cause.getCause()!=null) { pending.addLast(cause.getCause()); }
            // Rollback pode falhar após perda de conexão; Spring preserva a falha original separadamente.
            if(cause instanceof org.springframework.transaction.TransactionSystemException transaction
                    && transaction.getOriginalException()!=null && transaction.getOriginalException()!=cause) {
                pending.addFirst(transaction.getOriginalException());
            }
            if(cause instanceof FalhaConsumo safe) { return safe; }
            if(cause instanceof IntegridadeEventoException integrity) {
                return new FalhaConsumo(FalhaConsumo.Tipo.PERMANENTE,integrity.getMotivo().name());
            }
            if(cause instanceof TransientDataAccessException || cause instanceof RecoverableDataAccessException
                    || cause instanceof SQLTransientException || cause instanceof SQLRecoverableException
                    || cause instanceof java.net.SocketTimeoutException || cause instanceof java.net.ConnectException) {
                return new FalhaConsumo(FalhaConsumo.Tipo.TRANSITORIA,"PERSISTENCIA_TEMPORARIA");
            }
            if(cause instanceof SQLException sql && sql.getSQLState()!=null
                    && (sql.getSQLState().startsWith("08") || Set.of("40001","40P01","55P03","57014").contains(sql.getSQLState()))) {
                return new FalhaConsumo(FalhaConsumo.Tipo.TRANSITORIA,"PERSISTENCIA_TEMPORARIA");
            }
        }
        if(integrityFailure) {
            return new FalhaConsumo(FalhaConsumo.Tipo.PERMANENTE,"PERSISTENCIA_FALHOU");
        }
        return new FalhaConsumo(FalhaConsumo.Tipo.DESCONHECIDA,"FALHA_DESCONHECIDA");
    }
}
