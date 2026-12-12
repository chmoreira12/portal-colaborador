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
