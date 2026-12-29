# Decisões e riscos

Síntese das decisões do planejamento. [SRS](../SRS.md) · [Arquitetura](architecture.md)

| Tema | Escolha e motivação | Consequência |
|---|---|---|
| Domínio | Hospital único para concentrar o estudo nas tecnologias | Sem múltiplas unidades, triagem completa ou auditoria de versões |
| Duração das consultas | Fixar duração de uma hora e início em hora cheia para simplificar a identificação de conflitos | Sem configuração por médico, especialidade ou consulta |
| Agenda | Preservar desfechos e criar outra consulta na remarcação | O lembrete anterior precisa ser invalidado |
| Ciclo da consulta | Transições diretas de SCHEDULED para quatro estados terminais, conforme RN15 | A edição clínica pelo autor não reabre a consulta |
| Ausência | Médico ou enfermeiro registra NO_SHOW manualmente | O fim do horário não comprova a ausência do paciente |
| Conflitos | Reservar o horário para o médico e o paciente | Pares distintos podem consultar simultaneamente. Cancelar ou remarcar libera o horário original sem apagar o histórico. |
| Identidade | Seeds, múltiplos perfis e emissão de JWT no Appointment | Sem cadastro público, serviço de autenticação separado ou Gateway |
| Permissões de agenda | Médicos e enfermeiros administram qualquer agenda | O vínculo clínico é verificado separadamente. O registro e a edição cabem ao médico responsável. |
| Enfermagem | Indicar opcionalmente um enfermeiro na criação do agendamento | A indicação concede leitura durante o agendamento ativo e após o atendimento realizado, sem expiração. Criar a consulta não vincula automaticamente o profissional que a cadastrou. |
| Vínculos | Verificação síncrona na origem para refletir revogações na próxima consulta | Falha na verificação bloqueia a leitura que depende dela |
| Leitura clínica | PostgreSQL como fonte de verdade e Cassandra como projeção | Escritas e leituras podem divergir até o consumo do evento |
| Agenda futura | Resolver via gRPC no GraphQL | Evita replicar agenda e cria dependência de disponibilidade |
| Eventos | Fatos de negócio no Kafka para consumidores independentes | Exige tratar reentrega e avaliar ordenação |
| Publicação | Retry limitado e log após falha definitiva | Pode haver perda permanente de eventos depois do commit |
| Lembretes | MongoDB com reserva condicional e lease | Permite recuperação, mas não garante envio único |
| Prazo de envio | Antecedência configurável e agendamento futuro sem antecedência mínima | Processar atrasos imediatamente e repetir após falhas temporárias somente antes do início da consulta |
| Relógio de negócio | Usar java.time.Clock configurável na demonstração e nos testes | Preserva as horas cheias e permite observar o vencimento do lembrete sem esperar o horário real |
| Arquitetura interna | Clean Architecture nos três serviços com dependências voltadas para o domínio | Manter as integrações fora dos casos de uso e evitar módulos Maven adicionais por camada. |
| Repositório | Maven Multi-Module com POM raiz pai e agregador, três serviços e grpc-contracts | Build e testes conjuntos, versões centralizadas e implantação individual. Alterações nos contratos exigem verificar a compatibilidade entre clientes e servidor. |
| Desenvolvimento | Infraestrutura isolada ou ambiente completo via Compose | Manter os dois modos reproduzíveis |

## Limitações a reproduzir no README

- Uma falha entre persistir e publicar pode deixar um atendimento ausente, uma edição desatualizada ou um lembrete incorreto. Retomar o consumidor só recupera eventos que chegaram ao Kafka. Transactional Outbox e reconciliação ficam para evolução futura.
- A validação antes do envio reduz a janela para cancelamento concorrente. O estado ainda pode mudar entre a resposta e o log.
- Se a instância morrer depois do log e antes de registrar o sucesso, outra pode repetir o envio após a expiração da reserva. A idempotência no consumo não elimina esse risco.
- O envio é simulado. Um log comprova o processamento, sem comprovar recebimento pelo paciente.
- O controle de acesso é uma regra acadêmica. Usar dados fictícios e evitar informações clínicas, senhas ou tokens nos logs.

## Fora da primeira entrega

Redis, Service Discovery, Kubernetes, rastreamento distribuído, alta disponibilidade da infraestrutura, Event Sourcing, Testcontainers e provedor real de mensagens.
