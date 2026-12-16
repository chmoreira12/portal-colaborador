# Contratos REST preparados

colaborador-v1.openapi.json é OpenAPI 3.1 para onze operações já suportadas no
núcleo. Os controllers ainda não são registrados no runtime; não são APIs públicas
entregues. Bearer/GERENTE documentam a política futura, não autenticação implantada.
Atualização/situação de pessoas, consulta própria e sagas continuam indisponíveis.

Springdoc 3.2.1, Apache 2.0, somente em testes (starter-webmvc-api, sem Swagger UI).
Matriz oficial declara compatibilidade com Boot 4.1; versão construída em Boot
4.2 com swagger-core 3/Jackson 3. O BOM Boot 4.1.3 do projeto permanece responsável
por Spring/Jackson: integração binária e geração efetiva aguardam CI, sem executar
resolução/build local. Fontes: https://springdoc.org/#what-is-the-compatibility-matrix-of-springdoc-openapi-with-spring-boot,
https://github.com/springdoc/springdoc-openapi/releases/tag/v3.2.1 e pom oficial.

A geração usa controllers/Records/Bean Validation reais no contexto isolado, com
metadados HTTP complementares de teste. A conferência executável compara operações,
DTOs, obrigatoriedade, limites, segurança, headers e resposta com o contrato versionado;
também valida corpos HTTP contra os schemas OpenAPI. Não carregar a especificação
normativa para fabricar o documento gerado. Artefato gerado fica apenas em target.

Diferenças deliberadas: nomes de schemas de página genérica e títulos/operationId
podem variar na geração; comparação usa itens/campos, não nomes cosméticos. CPF
aceita máscara no transporte e é validado após normalização; metadados OpenAPI de
teste documentam ambas as formas, em vez do pattern canônico de armazenamento.
Limites Bean Validation se aplicam após trim; entradas e exemplos usam valores
normalizados. Nulabilidade opcional é explícita no normativo. Divergências relevantes
além dessas regras fazem o teste falhar; comportamento definitivo depende do CI.

O runtime não contém Springdoc. A configuração de teste normal desativa api-docs
para reproduzir sua ausência; apenas o contexto isolado da conferência o registra.
Nenhum profile/propriedade habilita controllers administrativos em produção.

## Conferência implementada na M02.05

CadastralControllersTest gera /v3/api-docs apenas no seu contexto e grava
`target/contracts/colaborador-v1.generated.json`. A geração não carrega o JSON
normativo: deriva mapeamentos/tipos dos controllers, com metadados declarados de
headers, segurança, erros, nulabilidade e formas de transporte após normalização.
A comparação verifica onze operações exatas, tipos de corpo, propriedades,
obrigatoriedade, limites de nome, parâmetros, headers e segurança. Corpos reais
HTTP também são validados pelo schema normativo via NetworkNT com formatos ativos.
Nomes genéricos de páginas/operationId/títulos não são critério de igualdade.
Patterns de sigla/matrícula gerados refletem forma normalizada; descrição do
normativo registra a normalização do transporte, sem fingir que JSON Schema
executa trim, conversão de telefone ou dígitos verificadores de CPF.

Dependências adicionais Spring Security config/web/test são somente de teste,
versões gerenciadas pelo Boot; sem starter de segurança produtivo, login fixo,
Decoder JWT ou autoconfiguração de usuário. Política isolada mantém CSRF nativo e
exige GERENTE; identidades são SecurityMockMvcRequestPostProcessors.user, sem
Principal manual ou validação fictícia de token. Isso testa acesso por papel no
slice e não JWT, sessões, identidade-service ou autorização produtiva.

**Pendência antes da M03.01:** @Email + allowlist corporativa podem aceitar um
endereço com TLD reservado que o format: email do NetworkNT rejeita. O teste
diagnóstico de CadastroEventContractTest mantém esse caso explícito. Resolver a
política comum de formatos/domínios antes de publicar eventos; a troca anterior
de fixtures não é correção universal dessa divergência. Nenhuma flexibilização
do schema ou validação produtiva foi introduzida neste bloco. Execução nova no CI.

### Compatibilidade cadastral e Kafka — M03.01

NetworkNT 3.0.9 (Apache 2.0, Jackson 3) passa ao runtime sem trocar versão. ContratoCadastro reutiliza schemas compilados com formatos assertivos. E-mail incompatível gera entrada inválida sanitizada; evento estruturalmente inválido é falha interna. RegistroOutbox valida antes do flush, na mesma transação cadastral/idempotente. Schemas canônicos estão em src/main/resources/contracts/kafka; caminhos históricos docs/contracts/kafka são links simbólicos para a mesma fonte, sem cópias divergentes. Resolução restrita aos dois schemas classpath, sem HTTP/DNS. O antigo diagnóstico de divergência foi substituído por regressão; efetividade aguarda CI. Eventos legados inválidos serão preservados, sem edição ou exclusão automática; recuperação exige ação autorizada.

Referência de procedência: https://github.com/networknt/json-schema-validator (API SchemaRegistry/ResourceLoaders; dependência já aprovada nos gates anteriores, novo escopo sujeito ao CI).

### Leitura identidade-service

Schema canônico permanece em colaborador-service/src/main/resources/contracts/kafka, referenciado por links de docs/contracts/kafka. identidade-service empacota cópia física do schema de leitura para Docker/build independente; CI executa cmp byte a byte antes dos builds, impedindo divergência silenciosa. Não há módulo Java compartilhado. NetworkNT3.0.9 compila uma vez, formatos assertivos e referências/metaschemas locais, sem HTTP/DNS. Leitura tolera campos opcionais; canonicalização usa somente campos conhecidos, normalizados por UUID/Instant/enums, null explícito e ordem fixa. Não persistir extras/payload, e não alterar equivalência sem migração compatível.


### 12E — consulta própria preparada

A especificação passa de onze para doze operações, incluindo GET /api/v1/pessoas/me (GERENTE ou COLABORADOR). O endpoint não recebe parâmetros de seleção; retorna MeusDadosResponse, ETag e no-store. Geração de Springdoc continua exclusiva de testes, comparando a especificação com controllers reais sem carregar o normativo para fabricar a saída. A matriz candidata e o serviço de titularidade são exercitados com JWT e sessão no contexto integrado; runtime permanece deny-all para negócios até M05.02. Mutações sensíveis de pessoas e saga continuam indisponíveis. CI deste incremento pendente.
