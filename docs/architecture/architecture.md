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

## Clean Architecture nos três serviços

Cada aplicação organiza as responsabilidades em pacotes internos. As dependências do código apontam para dentro. A proposta mantém os quatro módulos Maven já definidos.

| Pacote proposto | Responsabilidade |
|---|---|
| domain | Entidades, objetos de valor e regras do próprio serviço em Java puro |
| application | Casos de uso, entradas, saídas e interfaces necessárias para acessar recursos externos |
| adapters | Controllers, resolvers, consumidores, implementações de persistência e clientes externos. Traduzem os formatos externos para os modelos internos e vice-versa |
| infrastructure | Inicialização, composição dos componentes, configuração do Spring e dos protocolos |

Exemplo de revisão para o agendamento: o caso de uso de remarcação deve ser testável com substitutos em memória para as dependências externas. O domínio desconhece Kafka, JPA e Protobuf. Classes geradas por grpc-contracts permanecem na borda de cada aplicação. O módulo de contratos continua sendo uma biblioteca.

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
