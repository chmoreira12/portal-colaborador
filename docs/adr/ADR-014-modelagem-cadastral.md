# ADR-014 — Modelagem cadastral com Setor e Pessoa

**Status:** Aceita; modelagem e persistência da M02.01 concluídas e aprovadas pelo mentor. Regras de domínio posteriores continuam pendentes.
**Data do registro:** 2026-12-10  
**Marco(s):** M02

## Contexto

Gerentes e colaboradores compartilham os dados cadastrais e a unicidade global
de CPF, matrícula e e-mail. Separá-los em tabelas independentes dificultaria
garantir essa integridade no PostgreSQL. Setor é um cadastro próprio, com sigla
única e situação lógica, no mesmo domínio cadastral.

## Decisão

- Duas entidades principais: Setor e Pessoa, organizadas por funcionalidade.
- Pessoa representará GERENTE e COLABORADOR por um atributo de papel na mesma
  tabela; constraints de unicidade abrangerão ambos os papéis.
- Não criar herança artificial, classes-base ou tabelas por papel.
- Iniciar exclusivamente por Setor, UUID, situação textual, Instant UTC,
  versão otimista e migration SQL Flyway real, mantendo Hibernate em validate.
- Pessoa e seu relacionamento com Setor serão implementados em incremento
  posterior autorizado, respeitando vínculo obrigatório/opcional por papel.

## Alternativas consideradas

- Entidades/tabelas distintas por papel: duplicam mapeamentos e dificultam a
  unicidade global sem mecanismos adicionais.
- Herança JPA: acrescenta complexidade sem representar uma necessidade atual;
  uma entidade com papel atende ao contrato.

## Consequências e validação

Integridade global no próprio banco e mapeamento simples. As regras por papel
continuam exigindo validação de domínio; o atributo papel não substitui
autorização. A decisão por si só não cria endpoints nem implementa entidades. Testes de
Setor foram inicialmente escritos para PostgreSQL real e migration aplicada.

**Evolução em 10/12/2026:** Setor e V1 aprovados pelo mentor no commit `0b478b1`,
run `48606307271`. O incremento seguinte implementa Pessoa/V2 com papel
imutável, vínculo ManyToOne LAZY unidirecional sem cascade, setor obrigatório
por CHECK para colaborador e unicidade global no banco. Versão cadastral e
versão de integração são independentes; a segunda inicia em 1, sem fluxo de
incremento ainda. Validação de Pessoa no CI e testes concorrentes específicos
de unicidade permanecem pendentes. Regras semânticas de CPF/e-mail, telefone
local e setor ativo serão consolidadas no incremento de domínio.

**Encerramento da M02.01 em 10/12/2026:** Pessoa/V2 e relacionamento aprovados
em `1313dd6`; integridade concorrente e evolução V1→V2 aprovadas em `26740ba`,
run `48619483091` na primeira tentativa, conforme evidência reportada pelo mentor.
Os 55 testes (18 unitários e 37 de integração) passaram sem falhas, erros ou
ignorados. As quatro disputas de unicidade, o controle otimista de Pessoa e a
preservação do setor na evolução do schema foram comprovados; Trivy e SonarQube
Quality Gate aprovados. Produção e migrations foram preservadas no incremento
de testes. O encerramento é documental, sem nova execução local.

A decisão está implementada no escopo de modelagem/persistência, sem representar
aceite funcional dos cadastros. Semântica de CPF/e-mail, telefone local, setor
ativo, serviços/APIs e integração continuam nos incrementos previstos.
Próxima tarefa: M02.02 — domínio de setores, começando pelo SetorRepository,
ainda não implementado e dependente de autorização específica.

## Referências normativas

- [03-ARQUITETURA.md §6.4](../03-ARQUITETURA.md#64-modelagem-cadastral--setor-e-pessoa)
- [02-REQUISITOS.md §§3–5](../02-REQUISITOS.md)
- [05-CONTRATOS.md §§3–4](../05-CONTRATOS.md)
- [07-ROADMAP.md M02.01](../07-ROADMAP.md#5-m02--núcleo-cadastral-setores-pessoas-e-outbox)
