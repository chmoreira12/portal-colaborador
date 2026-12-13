package br.com.portalcolaborador.identidade.quarentena;
import java.time.Instant;
import java.util.UUID;
public record Ocorrencia(UUID id,String topico,int particao,long offset,UUID pessoaId,UUID eventId,Long versao,
        String payload,String codigo,String origem,String dlt,String estado,Instant criadaEm) { }
