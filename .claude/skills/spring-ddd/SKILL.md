---
name: spring-ddd
description: Pragmatic DDD layering for Java/Spring services. Use when the code follows a DDD layout (domain, application, presentation, infrastructure) or the user asks for DDD, and you are adding or changing aggregates, services, repositories, controllers or DTOs.
---

# Pragmatic DDD

## Layers

- **Domain**: entities and `*Repository` port interfaces in plain Java. Business behavior lives in entities. No Spring Data types.
- **Application**: prefer one use case interface per aggregate, grouping its operations, over several smaller interfaces. Names are flexible (e.g. `JobService` implemented by `JobServiceImpl`). DTOs and exceptions live here. Services orchestrate and map DTO <-> entity.
- **Presentation**: controllers depend on the use case interface, not its implementation. DTOs in and out; never expose entities.
- **Infrastructure**: `*RepositoryImpl` implements the domain port and delegates to a private final persistence delegate (e.g. a Spring Data repository).

## Call flow

```
Controller -> use case interface -> implementation -> Repository port -> RepositoryImpl -> persistence delegate -> DB
```

## Dependency direction

```
Presentation -> Application -> Domain <- Infrastructure
```

- Domain imports nothing from other layers.
- Infrastructure implements Domain ports.
- Presentation never touches Domain or Infrastructure directly.

## Don'ts

- No commands-in/domain-out; DTOs cross the Application <-> Presentation boundary.
- Avoid an interface per operation; prefer one per aggregate.
- No persistence framework repositories injected into services or controllers; use the domain port.
