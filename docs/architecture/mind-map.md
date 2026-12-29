# Mapa mental do projeto

[Requisitos](../SRS.md) · [Fluxos entre serviços](architecture.md)

```mermaid
mindmap
  root((Hospital único))
    Pessoas
      Médico
        Gerencia qualquer agenda
        Registra atendimentos sob sua responsabilidade
        Edita registros próprios
      Enfermeiro
        Gerencia qualquer agenda
        Lê dados clínicos com vínculo
      Paciente
        Consulta dados próprios
        Sem observações internas
    Agendamento
      PostgreSQL
      REST e Spring Security
        Seeds e múltiplos perfis
        Emissão de JWT
      Agenda e vínculos
      Registro clínico original
      Publicação no Kafka
    Histórico
      GraphQL
        Seleção de campos
        Respostas parciais
      Cassandra
        Projeção clínica via Kafka
      gRPC
        Agenda futura
        Verificação de vínculo
    Notificações
      Eventos de agenda
      MongoDB
        Reserva atômica
        Lease e recuperação
      Validação via gRPC
      Envio simulado por log
    Clean Architecture
      Domínio
      Casos de uso
      Adaptadores
      Infraestrutura
    Maven Multi-Module
      Parent POM e agregador
      Três aplicações Spring Boot
      grpc-contracts
    Qualidade
      Resilience4j
        Retry e Circuit Breaker
        TimeLimiter
        Bulkhead e RateLimiter
      Docker Compose
      Postman
      JUnit e Mockito
```
