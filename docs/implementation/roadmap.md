# Roteiro híbrido de 14 dias

[Requisitos](../SRS.md) · [Mapa mental](../architecture/mind-map.md) · [Contratos](../architecture/architecture.md) · [Limitações](../architecture/decisions.md)

Estimativa de 84 horas disponíveis. A proposta reserva 66 horas para trabalho planejado e 18 horas para integração, imprevistos e entrega. As horas são metas de planejamento. Os marcos abaixo ainda não foram executados.

## Como trabalhar em cada etapa

1. Escolha uma regra pendente do SRS que afete o fluxo do dia e registre a decisão antes de implementar.
2. O assistente prepara a parte convencional, incluindo DTOs, serviços, controllers e testes unitários que não resolvam o exercício. Em classes mistas, delimita o ponto de integração e deixa sua implementação para o aluno.
3. O aluno implementa a tecnologia em estudo, explica o comportamento esperado e testa uma falha. O assistente revisa o resultado e orienta com perguntas.
4. Atualizem a collection e o README conforme o fluxo funcionar. Marquem o item apenas depois de observar a evidência.

## Divisão do trabalho em Clean Architecture

- **Assistente** — preparar os pacotes, entidades, casos de uso convencionais, interfaces, DTOs, mapeamentos, REST, persistência relacional convencional, composição dos componentes e testes unitários dessas partes.
- **Aluno** — implementar os exercícios de Spring Security e JWT, GraphQL, gRPC, Kafka, MongoDB, Cassandra, Resilience4j e mecanismos distribuídos, inclusive quando a lógica estiver dentro de um caso de uso.
- **Revisão por fluxo** — verificar se as regras podem ser testadas sem subir o Spring e se tipos dos protocolos e bancos ficam fora do domínio e dos casos de uso. Em trechos mistos, o assistente prepara o restante da classe e identifica o ponto de trabalho do aluno.

## Fundamentos

| Dia | Assistente | Aluno | Evidência de conclusão |
|---|---|---|---|
| 1 · 4h | Documentação e estrutura inicial após revisão | Revisar conflitos e limites de horário das transições (RN15–16) | Exemplos de agendamentos válidos e inválidos definidos |
| 2 · 5h | Parent POM, três aplicações, módulo grpc-contracts vazio, Dockerfiles e Compose | Revisar conexões e definir configurações específicas das tecnologias | Build na raiz e por serviço, infraestrutura isolada e três aplicações iniciam |
| 3 · 6h | Entidades e dados fictícios de seed | Spring Security, JWT e regras de acesso | RF01 e casos básicos de RF02 no Postman |

### Pendências do dia 3 — Autorização por perfil (RF02)

O JWT já inclui os nomes dos perfis no claim `roles`.

- [ ] Corrigir a validação de `expirationSeconds` em `JwtProperties`. Usar restrições compatíveis com `Duration`, definir a duração nos testes e confirmar a inicialização do Spring.
- [ ] Converter `roles` em autoridades `ROLE_*` com `JwtGrantedAuthoritiesConverter` e `JwtAuthenticationConverter` na cadeia do Spring Security.
- [ ] Aplicar as permissões por perfil sem remover as verificações de vínculo e autoria do domínio.
- [ ] Testar tokens com um e vários perfis, acesso permitido, autenticação ausente (401) e perfil sem permissão (403). Confirmar que um paciente não consulta a agenda de outro.
- [ ] Definir como os serviços devem tratar uma revogação de perfil enquanto um token anterior ainda for válido.

## Fluxos de ponta a ponta

| Dia | Assistente | Aluno | Evidência de conclusão |
|---|---|---|---|
| 4 · 6h | REST, regras convencionais e testes da agenda | Testar disputas simultâneas por médico e por paciente e verificar permissões | RF03 e RF04 no PostgreSQL |
| 5 · 6h | Estrutura de notificações e simulação de envio | Kafka e persistência inicial em MongoDB | Criar consulta gera lembrete persistido |
| 6 · 6h | Cenários de teste e relógio controlável | Alterações, remarcação, cancelamento e reentrega | RF07 e RNF07 com evento atrasado, cancelamento e remarcação |
| 7 · 6h | Registro e edição clínica convencionais | Eventos clínicos, consultas e modelagem Cassandra | RF05 com projeção atualizada após edição |
| 8 · 6h | Dados de teste e revisão de permissões | GraphQL, seleção de campos e restrições por perfil | Paciente consulta o próprio histórico sem observações internas |
| 9 · 6h | Cenários de indisponibilidade | Definir .proto e geração de classes em grpc-contracts, implementar servidor e clientes de agenda, vínculos e lembretes | RF02, RF06, RF08 e RNF01–02, incluindo recuperação antes do início e descarte no horário da consulta |
| 10 · 5h | Preparar falhas controladas e revisar resultados | Aplicar os cinco padrões de Resilience4j conforme o risco | RNF05 com evidências de limites e recuperação |
| 11 · 5h | Roteiro de concorrência e revisão | Reserva atômica, lease e recuperação | RNF03 com duas instâncias e interrupção de uma delas |
| 12 · 5h | JUnit, Mockito, README e collection | Verificar integrações, permissões e projeções | RNF04 e RNF06, execução limpa e checklist do SRS |

## Reserva e entrega

- [ ] **Dias 13 e 14, mais folgas anteriores.** Corrigir problemas, repetir a demonstração do zero e checar o acesso ao repositório aberto.
- [ ] Priorizar requisitos da FIAP se houver atraso. Registrar qualquer mudança de escopo antes de adiar exercícios complementares.
- [ ] Conferir se a documentação distingue o comportamento demonstrado das limitações e melhorias futuras.
