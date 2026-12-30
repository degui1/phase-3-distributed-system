# Arquitetura e contratos de negócio

[Requisitos](../SRS.md) · [Decisões](decisions.md) · [Roteiro](../implementation/roadmap.md)

```mermaid
flowchart TD
    U[Postman] -->|REST e login| A[Appointment Service]
    U -->|GraphQL| H[History Service]
    A --> P[(PostgreSQL)]
    A -->|Publica fatos| K[Kafka]
    K -->|Agenda| N[Notification Service]
    K -->|Atendimentos| H
    H --> C[(Cassandra)]
    N --> M[(MongoDB)]
    H -.->|gRPC para agenda e vínculos| A
    N -.->|gRPC para validar agendamento| A
    N --> L[Log de envio]
```

## Estrutura interna dos serviços

O projeto segue a organização do phase-2-data-guardian. Para entender o fluxo, acompanhe a criação de uma consulta pelo Appointment Service.

| Pacote | Exemplo e responsabilidade |
|---|---|
| infra.http.controllers | AppointmentController recebe o DTO e encaminha o ID do usuário autenticado. |
| infra.http.dto.request.appointment | CreateAppointmentRequest representa o corpo HTTP. |
| application.usecase | AppointmentUseCase define as operações disponíveis. |
| domain.services | AppointmentService implementa o caso de uso, carrega o ator por ID e verifica as permissões. |
| domain.entity e domain.exception | Appointment controla as transições. As exceções descrevem falhas de negócio. |
| application.repository | AppointmentRepository e UserRepository definem o acesso aos dados. |
| infra.database.adapters | AppointmentPersistenceAdapter implementa AppointmentRepository e delimita as transações de remarcação e conclusão. |
| infra.database.repository | AppointmentJpaRepository, UserJpaRepository e ClinicalRecordJpaRepository usam Spring Data JPA. |
| infra.database.entity e infra.database.mapper | Classes JPA representam tabelas. Os mapeadores fazem a conversão entre persistência e domínio. |
| infra.http.mapper e infra.http.dto.response | AppointmentResponseMapper produz o DTO que o controller devolve. |
| infra.http.exception | CustomControllerAdvice traduz erros em respostas HTTP. |
| infra.configuration | AppointmentConfiguration liga a interface à implementação. SecurityConfiguration e JwtConfiguration configuram a segurança. |

As classes de domínio e os contratos de aplicação são Java puro. User e Appointment são records de domínio. UserJpaEntity e AppointmentJpaEntity são classes de persistência, como na fase 2. O Hibernate valida as tabelas criadas pelo schema.sql. A atualização por JPQL exige o estado SCHEDULED para evitar duas transições concorrentes. As restrições de unicidade continuam protegendo cada horário de médico e paciente. History e Notification seguem a mesma convenção nos pacotes já existentes e receberão os adaptadores próprios de cada tecnologia conforme os exercícios avançarem.

## Organização do build

O pom.xml raiz agrega quatro módulos e serve como Parent POM para centralizar versões e configuração de plugins. Cada módulo declara suas dependências no próprio pom.xml.

| Módulo | Artefato | Papel no gRPC |
|---|---|---|
| appointment-service | Aplicação Spring Boot | Servidor |
| history-service | Aplicação Spring Boot | Cliente de agenda e vínculos |
| notification-service | Aplicação Spring Boot | Cliente de validação de agendamento |
| grpc-contracts | Biblioteca JAR | Arquivos .proto e classes geradas |

Os três serviços dependem de grpc-contracts no build. A biblioteca não é um processo nem exige container. Entidades, repositórios e regras de negócio ficam nos respectivos serviços. Cada aplicação tem Dockerfile próprio, com acesso ao POM raiz e ao módulo de contratos durante o build.

A verificação planejada é executar `mvn clean verify` na raiz e repetir para um único serviço com suas dependências, por exemplo `mvn -pl history-service -am verify`.

## Propriedade dos dados

| Serviço | Dados próprios | Responsabilidade |
|---|---|---|
| Appointment | Contas, perfis, vínculos, agenda e registros clínicos originais | Receber escritas, emitir JWT e responder verificações |
| History | Projeção clínica de leitura | Atender GraphQL e obter agenda futura na origem |
| Notification | Lembretes, tentativas, reservas e resultados | Programar, validar, simular envio e recuperar trabalho interrompido |

Cada serviço acessa apenas seu banco. A aplicação que recebe uma requisição protegida valida o JWT localmente. A assinatura do token não comprova que um vínculo assistencial continua ativo.

## Fluxos a demonstrar

1. **Remarcação.** Appointment encerra o agendamento original e registra o novo. Notification recebe a informação dos dois IDs e substitui a programação. Uma entrega repetida não deve gerar outro lembrete.
2. **Histórico.** Appointment grava o atendimento no PostgreSQL. History consome a conclusão e posteriores alterações pelo Kafka. A leitura no Cassandra pode ficar temporariamente defasada.
3. **Consulta combinada.** History verifica o acesso necessário e resolve os campos solicitados. A agenda futura vem de Appointment via gRPC. Uma falha isolada nesse campo pode produzir valor nulo e erro sem ocultar campos já autorizados. Se a verificação de vínculo falhar, o histórico dependente dela fica bloqueado.
4. **Lembrete.** Notification reserva o registro vencido, valida o agendamento por gRPC e simula o envio por log. O registro persistido permite recuperar reservas expiradas. Se o evento chegar atrasado, processar imediatamente enquanto a consulta for futura. Após falha temporária, reagendar a tentativa. A partir do início da consulta, descartar o lembrete. Cancelamentos e remarcações invalidam o lembrete antigo.

## Contratos a desenhar durante o aprendizado

| Interface | Decisão do aluno | Caso de teste |
|---|---|---|
| REST | Operações, validação, erros e identidade do autor | Alteração de registro por outro médico |
| Kafka | Eventos, identidade, chave, ordem e dados mínimos por consumidor | Repetir uma remarcação e atrasar uma alteração antiga |
| GraphQL | Campos, filtros, nulabilidade e autorização | Solicitar campo restrito junto a campo permitido |
| gRPC | Mensagens, autenticação interna, prazos e erros | Diferenciar ausência de vínculo de serviço indisponível |

Nomes de endpoints, tópicos, arquivos de contrato e estruturas físicas de banco serão registrados após as respectivas decisões. Não compartilhar diagnósticos com o consumidor de lembretes.
