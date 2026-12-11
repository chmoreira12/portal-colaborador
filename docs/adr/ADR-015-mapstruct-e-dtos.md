# ADR-015 — MapStruct e DTOs em Java Records

**Status:** Aceita; configuração, geração/compilação MapStruct e testes de DTOs/Mapper aprovados pelo mentor em bb330bd.
**Data:** 2026-12-10
**Marco:** M02.02

## Contexto

As próximas operações cadastrais precisam de contratos explícitos, evitando
exposição de entidades JPA e alteração de atributos não editáveis. O mentor
definiu MapStruct como padrão para os microsserviços Java antes da implementação.

## Decisão

- MapStruct 1.6.3, versão Maven única; annotations como dependência e processor
  somente no caminho de annotation processing do Compiler Plugin gerenciado pelo Boot.
- DTOs em Records, com Bean Validation após normalização no construtor compacto.
- Para Setor, extrair apenas nome/sigla/descrição para funções puras compartilhadas,
  preservando integralmente a normalização da entidade já aprovada.
- Mapper Spring, unmappedTargetPolicy ERROR; criação pelo construtor da entidade,
  respostas completa/resumida e atualização MappingTarget com allowlist de campos.
- PUT remove descrição quando null; atributos de identidade, versão, situação
  e criação não são atualizados pelo mapper cadastral.
- Testes unitários obtêm o mapper gerado pela fábrica oficial, sem mocks,
  contexto Spring ou banco. Código gerado não é versionado.

## Alternativas e consequências

Mapeamento manual repete código; bibliotecas reflexivas deslocam erros para
runtime. MapStruct gera chamadas Java tipadas e reduz repetição, ao custo de
annotation processing obrigatório no build. Não adicionar Lombok, ModelMapper,
BaseMapper ou configurações compartilhadas prematuras. Mappers não contêm
regras de negócio, consultas ou transações. Na implementação inicial, a geração
real aguardava o CI; a aprovação está registrada abaixo.

## Evidência aprovada

Commit `bb330bd`, run `48671120949` aprovado na primeira tentativa, conforme
confirmação do mentor: 84 testes (44 unitários e 40 de integração), incluindo
19 de DTOs e 7 do Mapper. Geração e compilação do MapStruct comprovadas; Trivy,
JaCoCo e SonarQube Quality Gate aprovados. Não houve repetição local nesta sessão.
Essa evidência não valida o incremento seguinte de cadastro no SetorService;
M02.02 permanece em andamento.

## Referências

- [Guia oficial MapStruct 1.6.3](https://mapstruct.org/documentation/stable/reference/html/)
- [Arquitetura](../03-ARQUITETURA.md), [contratos §4](../05-CONTRATOS.md#4-normalização-e-dtos-cadastrais).
