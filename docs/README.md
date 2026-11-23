# Diagrams — Customer Management API

| Diagram | Source (editable) | Image |
|---|---|---|
| UML class diagram (simple) | [`class-diagram.mmd`](class-diagram.mmd) | [`class-diagram.png`](class-diagram.png) |
| UML class diagram (detailed reference) | [`class-diagram-detailed.mmd`](class-diagram-detailed.mmd) | [`class-diagram-detailed.png`](class-diagram-detailed.png) |
| ER diagram (Chen notation) | [`er-diagram-chen.dot`](er-diagram-chen.dot) | [`er-diagram-chen.svg`](er-diagram-chen.svg) |

## UML class diagram

GitHub renders this Mermaid block natively:

```mermaid
classDiagram
    direction LR

    class CustomerResource {
        <<REST>>
        +list() Response
        +getById(id) Response
        +create(body) Response
        +update(id, body) Response
        +delete(id) Response
        +getNoSaleStreak(id) Response
    }

    class CustomerService {
        +create(data) Customer
        +update(id, data) Customer
        +deactivate(id) void
        +getNoSaleStreak(id) NoSaleStreak
    }

    class NoSaleStreakCalculator {
        <<Greedy>>
        +calculate(visits) NoSaleStreak
    }

    class Customer {
        <<Entity>>
        -Long id
        -String name
        -PhoneNumber phone
        -Set~VisitDay~ visitDays
        -CustomerStatus status
        +deactivate() void
    }

    class Visit {
        <<Entity>>
        -Long id
        -LocalDate visitDate
        -VisitOutcome outcome
        -BigDecimal amount
    }

    class PhoneNumber {
        <<Value Object>>
        -String value
    }

    class VisitDay {
        <<enumeration>>
        MON
        TUE
        WED
        THU
        FRI
        SAT
    }

    class VisitOutcome {
        <<enumeration>>
        SALE
        NO_SALE
    }

    CustomerResource --> CustomerService : uses
    CustomerService --> Customer : manages
    CustomerService --> NoSaleStreakCalculator : uses
    Customer "1" --> "0..*" Visit : has
    Customer *-- PhoneNumber
    Customer *-- VisitDay
    Visit --> VisitOutcome
```

## ER diagram (Chen notation)

![ER diagram in Chen notation](er-diagram-chen.svg)

- **Rectangles:** entities (`CUSTOMER`, `VISIT`)
- **Diamond:** relationship (`RECEIVES`, 1:N)
- **Ovals:** attributes; **underlined** = primary key
- **Double oval:** multivalued attribute (`visit_day` → table `customer_visit_day`)

## How to regenerate the images

```bash
# UML (Mermaid CLI)
npx -p @mermaid-js/mermaid-cli mmdc -i class-diagram.mmd -o class-diagram.png -w 2000 -s 2 -b white

# ER (Graphviz)
neato -Tsvg er-diagram-chen.dot -o er-diagram-chen.svg
neato -Tpng -Gdpi=150 er-diagram-chen.dot -o er-diagram-chen.png
```
