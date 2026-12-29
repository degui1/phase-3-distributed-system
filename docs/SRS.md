# Sistema hospitalar | Especificação de requisitos

FIAP · Tech Challenge da fase 3 · Versão 0.1 para revisão

[Mapa mental](architecture/mind-map.md) · [Arquitetura e contratos](architecture/architecture.md) · [Decisões e riscos](architecture/decisions.md) · [Roteiro de implementação](implementation/roadmap.md)

## Objetivo e escopo

Em um único hospital, profissionais organizam a agenda e registram atendimentos. Pacientes consultam seus dados. O sistema programa lembretes automaticamente e simula o envio por log. A demonstração acadêmica usa dados fictícios.

O enunciado exige segurança, GraphQL, serviços separados e comunicação assíncrona. O projeto adota JWT conforme as aulas e escolhe Kafka entre as opções permitidas. O terceiro serviço, gRPC, os dois bancos NoSQL e o Resilience4j são objetivos de aprendizado.

## Atores e autorização

| Operação | Médico | Enfermeiro | Paciente |
|---|---|---|---|
| Criar, cancelar e remarcar consultas | Qualquer agenda | Qualquer agenda | Não |
| Registrar ausência (NO_SHOW) | Qualquer agenda | Qualquer agenda | Não |
| Ver agendamentos | Sim | Sim | Apenas próprios |
| Ver diagnósticos e prescrições | Com vínculo médico | Com vínculo assistencial | Apenas próprios |
| Ver observações internas | Com vínculo médico | Com vínculo assistencial | Não pelo perfil de paciente |
| Registrar atendimento | Apenas o médico responsável | Não | Não |
| Editar atendimento | Apenas de sua autoria | Não | Não |

- **RN01** Cada conta pode ter vários perfis simultâneos. A permissão para uma ação depende também do recurso solicitado. O caso de um profissional consultando o próprio prontuário ainda requer decisão.
- **RN02** O médico ganha acesso ao histórico do paciente quando é o responsável por um agendamento ativo ou já atendeu esse paciente. Ao cancelar ou transferir o último agendamento, a próxima verificação deve negar acesso se não houver outro vínculo válido.
- **RN03** O enfermeiro precisa estar vinculado ao atendimento para consultar dados clínicos. Ter criado o agendamento, por si só, não concede esse acesso. Ao criar o agendamento, é possível indicar um único enfermeiro ou deixar o campo vazio. A indicação estabelece o vínculo assistencial. O enfermeiro indicado tem acesso de leitura ao histórico clínico do paciente enquanto o agendamento estiver ativo e mantém esse acesso sem expiração se o atendimento for realizado. Cancelamento, remarcação ou falta encerram o vínculo daquele agendamento. Outro vínculo ativo ou atendimento realizado com o enfermeiro preserva o acesso.
- **RN04** Preservar agendamentos realizados, cancelados, remarcados e com falta. Remarcar encerra o original como REMARCADO e cria outro com ID distinto e referência entre ambos. Não há versionamento geral das alterações.
- **RN05** Histórico de agendamentos e registro clínico são distintos. Um cancelamento ou uma falta não gera diagnóstico ou prescrição.
- **RN06** Toda consulta ocupa uma hora na agenda, independentemente do médico ou da especialidade. Uma consulta marcada para 09h00 termina às 10h00. A mesma duração se aplica às remarcações.
- **RN07** Criações, alterações de horário e remarcações só admitem início em hora cheia, com minutos, segundos e frações de segundo iguais a zero. Aceitar 09:00 e 10:00 quanto ao formato de horário. Rejeitar 09:30, 10:15 e 10:00:01.
- **RN08** No mesmo dia e horário, um médico só pode ter uma consulta ativa. Um paciente também só pode ter uma consulta ativa, mesmo com médicos diferentes. Consultas com médicos e pacientes distintos podem ocorrer simultaneamente.
- **RN09** O cancelamento libera o horário para o médico e o paciente. A remarcação libera o horário original e ocupa o novo. Os registros anteriores permanecem no histórico.
- **RN10** Agendar ou remarcar somente para um instante futuro, sem antecedência mínima. Continuam valendo a hora cheia e as regras de conflito.
- **RN11** A antecedência do lembrete é configurável. Se o horário previsto já chegou, inclusive por atraso do evento, iniciar o processamento imediatamente. Validar o agendamento antes do envio.
- **RN12** Cancelar o lembrete de uma consulta cancelada. Na remarcação, cancelar o anterior e aplicar a mesma política ao novo agendamento.
- **RN13** Após falha temporária de validação ou envio, reagendar a tentativa enquanto a consulta for futura. No instante de início ou depois dele, descartar o lembrete sem enviar nem reagendar.
- **RN14** Médico ou enfermeiro registra manualmente a ausência de um paciente em consulta agendada. O término do horário reservado não altera automaticamente o estado para NO_SHOW. Preservar o agendamento sem gerar atendimento clínico.
- **RN15** Todo agendamento começa em SCHEDULED. Apenas esse estado admite as transições abaixo. CANCELLED, RESCHEDULED, COMPLETED e NO_SHOW são terminais. A remarcação cria outro agendamento em SCHEDULED. Não há estado IN_PROGRESS.
- **RN16** O médico responsável pode editar seu registro clínico a qualquer momento após a conclusão. A edição mantém o agendamento em COMPLETED.
- **RN17** Médicos e enfermeiros podem criar, remarcar, cancelar e registrar faltas em qualquer agenda, respeitando as regras de horário e estado. Essas ações não concedem vínculo clínico. Só o médico responsável pela consulta pode registrar o atendimento e editar seu registro.

### Transições e critérios de aceite (RF04 e RF05)

Cada exemplo considera uma consulta independente das 09h00 às 10h00. Aplicar também as permissões do ator. Operações recusadas preservam o estado anterior.

| Ação em SCHEDULED | Destino | Condição temporal | Verificação de limite |
|---|---|---|---|
| Cancelar | CANCELLED | Antes do início | Aceitar às 08h59 e recusar às 09h00 |
| Remarcar | RESCHEDULED | Antes do início da consulta original | Aceitar às 08h59 e recusar às 09h00 |
| Registrar atendimento | COMPLETED | A partir do início | Recusar às 08h59 e aceitar às 09h00 |
| Registrar ausência | NO_SHOW | Estritamente após o término | Recusar às 10h00 em ponto e aceitar às 10h00min01s |

Após concluir um atendimento, tentar registrar ausência e verificar que a consulta continua em COMPLETED. Confirmar que o autor ainda pode editar o diagnóstico e que outro médico não pode.

## Requisitos funcionais e critérios de aceite

Cada linha define um cenário verificável para a entrega. Os cenários ainda não foram executados.

| ID | Comportamento | Evidência esperada |
|---|---|---|
| RF01 | Autenticar contas de seed e emitir JWT | Login válido emite token. Credenciais inválidas falham. Recurso protegido rejeita token inválido ou expirado. |
| RF02 | Autorizar por perfil, vínculo e autoria | Um paciente não acessa dados de outro. Um médico vinculado lê o histórico e não edita o registro de outro autor. Enfermeiro sem vínculo vê a agenda, sem dados clínicos. |
| RF03 | Criar e editar consultas | Médico e enfermeiro conseguem criar e alterar. Paciente não consegue. Cada criação ou alteração bem-sucedida gera tentativa de publicação no Kafka. |
| RF04 | Registrar desfechos e remarcações | A consulta original permanece consultável. A nova tem outra data e ID. Após processar a remarcação, o lembrete antigo fica inativo e o novo é programado. |
| RF05 | Registrar e editar atendimento | Após o consumo dos eventos de conclusão e de correção, a consulta GraphQL reflete os dados clínicos atualizados sem duplicar o atendimento. |
| RF06 | Consultar por paciente via GraphQL | Demonstrar uma consulta com histórico e agenda futura e outra somente com futuras. O paciente não obtém observações internas mesmo pedindo o campo explicitamente. |
| RF07 | Programar e atualizar lembretes | Criar uma consulta futura, reiniciar o serviço e verificar que o lembrete permanece. Reentregar o mesmo evento não cria outro lembrete. |
| RF08 | Validar e simular o envio | Ao vencer o prazo, uma consulta válida gera log identificável pelo ID. Se a validação confirmar cancelamento ou remarcação, o lembrete antigo não é enviado. |

### Cenários de aceite da agenda (RF03 e RF04)

Considere uma consulta ativa de Ana com o Dr. Carlos às 09h. Cada cenário começa com essa mesma agenda e ocorre na mesma data.

| Operação | Resultado esperado |
|---|---|
| Marcar Bruno com o Dr. Carlos às 09h | Rejeitar por conflito do médico |
| Marcar Ana com a Dra. Maria às 09h | Rejeitar por conflito da paciente |
| Marcar Bruno com a Dra. Maria às 09h | Aceitar |
| Cancelar a consulta e criar uma nova consulta de Ana com o Dr. Carlos às 09h | Aceitar a nova consulta e preservar a cancelada |
| Transferir a consulta para 10h e marcar Bruno com o Dr. Carlos às 09h | Aceitar e preservar o registro original como remarcado |

**Enfermagem (RF02–RF03).** Aceitar agendamentos sem enfermeiro ou com um enfermeiro indicado. Rejeitar a indicação de dois enfermeiros na mesma consulta. Se Ana criar uma consulta e indicar Bruno, ambos enfermeiros, apenas Bruno ganha acesso clínico por esse agendamento. Nenhum deles pode editar o atendimento. Após a conclusão, Bruno mantém a leitura. Em um cenário separado, cancelar a única consulta vinculada antes do atendimento e verificar que Bruno perde o acesso.

**Permissões (RF02–RF05).** Em cenários independentes, um médico sem vínculo com a paciente cria, remarca, cancela ou registra falta na agenda de outra médica. Repetir com um enfermeiro sem vínculo assistencial. Confirmar que ambos continuam sem acesso ao histórico clínico e não podem registrar nem editar o atendimento. Verificar que a médica responsável consegue registrar e editar o próprio atendimento.

**Concorrência.** Com o horário livre, enviar simultaneamente duas solicitações para o mesmo médico e pacientes diferentes. Repetir com o mesmo paciente e médicos diferentes. Em cada disputa, confirmar apenas uma solicitação, informar conflito na outra e verificar que existe uma única consulta ativa para o participante disputado.

**Ausência (RF04).** Deixar o horário de uma consulta agendada terminar sem intervenção. Confirmar que ela continua agendada. Verificar que o paciente não consegue registrar a falta. Em testes separados, confirmar que médico e enfermeiro conseguem registrar NO_SHOW e que nenhum registro clínico é criado.

### Cenários de aceite dos lembretes (RF07 e RF08)

Considerar cenários independentes, consulta às 15h e antecedência de cinco minutos para o teste.

| Situação | Resultado esperado |
|---|---|
| Agendamento feito às 14h58 ou evento recebido com atraso às 14h58 | Validar e enviar imediatamente se a consulta estiver ativa |
| Validação indisponível às 14h55, nova tentativa às 14h58 com consulta ativa | Manter pendente durante a falha e enviar após a validação |
| Evento ou nova tentativa às 15h00 ou depois | Descartar sem envio nem nova tentativa |
| Cancelamento confirmado antes do envio | Inativar o lembrete |
| Remarcação para 16h antes do envio | Cancelar o lembrete anterior e programar o novo para 15h55 |

## Requisitos não funcionais

| ID | Garantia ou limite | Como verificar |
|---|---|---|
| RNF01 | Validação local do JWT e negativa por padrão se o vínculo exigido não puder ser confirmado | Indisponibilizar Appointment e tentar ler dados clínicos como profissional. Nenhum dado protegido deve ser retornado. |
| RNF02 | Falhas parciais no GraphQL | Com acesso já autorizado de forma independente, simular falha da agenda. Histórico disponível, campo de futuras nulo e erro com caminho do campo. |
| RNF03 | Recuperação após interrupção | Duas instâncias disputam o mesmo lembrete. Apenas uma obtém a reserva válida. Interrompê-la e verificar recuperação após expiração. |
| RNF04 | Consistência eventual da projeção clínica | Pausar o consumidor, concluir atendimento e retomá-lo. Verificar convergência após processamento do evento publicado. |
| RNF05 | Resiliência com limites explícitos | Definir e demonstrar Retry, Circuit Breaker, TimeLimiter, Bulkhead e RateLimiter. Operações protegidas e valores serão decididos durante os exercícios. |
| RNF06 | Execução reprodutível | Validar infraestrutura isolada com aplicações na IDE e ambiente completo em Docker Compose. |

### RNF07 — Relógio de negócio configurável

Usar java.time.Clock para fornecer a hora de referência do agendamento e dos lembretes. No uso normal, acompanhar o tempo real. Na demonstração e nos testes, permitir controlar o instante de referência sem alterar o relógio do sistema operacional. Manter a mesma linha do tempo nos serviços que verificam a data da consulta ou decidem se o lembrete está vencido. Preservar RN06 e RN07 em todos os ambientes. Como limite proposto, manter a validade dos tokens JWT e os timeouts de rede em tempo real.

**Cenário de aceite proposto.** Configurar antecedência de cinco minutos apenas para este teste. Às 14h50 simuladas, agendar para 15h00 e aguardar o registro do lembrete. Às 14h54, executar uma verificação e confirmar a ausência de envio. Avançar para 14h55, permitir nova verificação e confirmar o log de envio após validação. O avanço do relógio, sozinho, não executa o agendador de tarefas.

### RNF08 — Clean Architecture

Aplicar Clean Architecture nos três serviços. Domínio e casos de uso não dependem de Spring, drivers de banco ou tipos de transporte. Verificar as dependências dos pacotes e executar testes unitários de regras de negócio sem iniciar o contexto Spring ou serviços externos.

## Decisões pendentes

Resolver uma questão por vez no [roteiro](implementation/roadmap.md). As opções ainda abertas não são requisitos aprovados.

1. Como tratar perfis sobrepostos no próprio prontuário?
2. Quais valores padrão usar para a antecedência do lembrete e o intervalo entre tentativas?
3. Como proteger as chamadas internas e lidar com eventos repetidos ou fora de ordem?

## Entrega acadêmica

- [ ] Repositório aberto com código e instruções de execução dos dois modos.
- [ ] README com arquitetura, endpoints efetivos, contas fictícias, limitações e demonstração dos lembretes.
- [ ] Collection Postman com login, operações permitidas e negadas, agendamento e GraphQL.
- [ ] Testes unitários com JUnit e Mockito. Testcontainers fica para evolução futura.
- [ ] Confirmar se a simulação por logs atende à expectativa de envio do avaliador.
