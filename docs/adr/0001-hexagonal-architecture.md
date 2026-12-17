# ADR-0001: Hexagonal architecture (ports and adapters), one hexagon per lab

- Status: Accepted
- Date: 2026-12-17

## Context

Every lab here shows the same thing: one business flow, implemented twice, with a bottleneck
(BEFORE) and without it (AFTER). The first version was a plain Controller / Service / Repository
stack. That made the two variants hard to compare:

- the controller chose the variant with `if ("before".equals(variant))`,
- Before and After were separate classes mixing business rules, transactions, JPA and Redis,
- nothing stopped a domain class from depending on JPA or a controller from running SQL.

What differs between Before and After is almost always **how** we talk to the outside world
(a whole-heap spreadsheet vs. a streaming one, a DB read-modify-write vs. an atomic Redis gate),
not the business rule itself. That is exactly what ports and adapters separate.

## Decision

Each lab (`event`, `excel`) is its own hexagon:

```
<lab>/
├── domain/                 plain Java: records, rules, business exceptions
├── application/
│   ├── port/in/            use cases (what the outside world can ask)
│   ├── port/out/           what the use cases need (DB, Redis, PG, spreadsheet)
│   └── service/            use case implementations, one per strategy
└── adapter/
    ├── in/web/             HTTP
    └── out/                JPA, QueryDSL, Redis, POI, Hikari, fake PG
```

- **Strategy pattern for the variants.** Both implementations of a use case implement the same
  inbound port and declare their `Variant`. `VariantRegistry` maps BEFORE/AFTER to them and fails at
  startup if one is missing or doubled. Controllers no longer branch.
- **The bottleneck fix is visible as an adapter swap.** In Lab 2 the services differ only in the
  ports they are wired to (`LoadTaskRowsPort` + in-memory sheet vs. `StreamTaskRowsPort` +
  streaming sheet + throttle). In Lab 1 the AFTER service uses a `StockGatePort` (Redis) and a
  `ConfirmOrderPort` (atomic conditional UPDATE) instead of read-modify-write.
- **JPA entities are adapter details.** `*JpaEntity` classes are package-private inside
  `adapter.out.persistence` and mapped to domain records there.
- **Rules are enforced by tests** (`HexagonalArchitectureTest`, ArchUnit): onion layering per lab,
  domain free of Spring/JPA/QueryDSL/POI, application free of infrastructure, labs independent,
  JPA entities never referenced outside persistence adapters.

## Pragmatic exceptions

- The application layer may use Spring stereotypes (`@Service`, `@Component`), `@Value` and
  `@Transactional`. Writing our own transaction port would add code without adding clarity here,
  and in Lab 1 the transaction boundary **is** the subject of the experiment (BEFORE holds a
  transaction across the payment call on purpose).
- Everything both labs share lives in `dev.m3.lab.global` (the usual place for shared code in Korean
  Spring projects): `global/config` for bean wiring, `global/variant` for the strategy lookup,
  `global/web` for web helpers, and the DB pool status as a small hexagon of its own
  (`PoolStatusQuery` -> `ConnectionPoolPort` <- `HikariPoolAdapter`). Pool *settings* stay in
  `application.yml`; only the adapter knows the pool is Hikari. `global` never depends on a lab.
- The showcase site (`dev.m3.lab.site`) is a thin read model over benchmark files and is not a hexagon.

## Consequences

- More types than the layered version (ports, adapters, mapping). Accepted: each lab is small and the
  structure is the point of a portfolio.
- Use cases are unit-tested with in-memory fakes of their ports (e.g. 1,000 concurrent orders against
  an in-memory gate in `GatedPlaceOrderServiceTest`), with no Spring context, DB or Redis.
- A new lab is a new hexagon; a new improvement is a new strategy implementation plus adapters.
