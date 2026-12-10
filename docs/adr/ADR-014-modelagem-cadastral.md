# ADR-014 — Modelagem cadastral com Setor e Pessoa

**Status:** Aceita pelo mentor; implementação incremental e validação de persistência em andamento.  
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
autorização. A decisão não cria endpoints nem implementa Pessoa. Testes de
Setor usarão PostgreSQL real e migration aplicada, com execução pendente no CI.

## Referências normativas

- [03-ARQUITETURA.md §6.4](../03-ARQUITETURA.md#64-modelagem-cadastral--setor-e-pessoa)
- [02-REQUISITOS.md §§3–5](../02-REQUISITOS.md)
- [05-CONTRATOS.md §§3–4](../05-CONTRATOS.md)
- [07-ROADMAP.md M02.01](../07-ROADMAP.md#5-m02--núcleo-cadastral-setores-pessoas-e-outbox)
