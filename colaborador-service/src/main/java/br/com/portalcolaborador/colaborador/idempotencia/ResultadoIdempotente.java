package br.com.portalcolaborador.colaborador.idempotencia;
import java.util.UUID;
record ResultadoIdempotente(UUID id, String hash, String tipo, String resposta, String estado) { }
