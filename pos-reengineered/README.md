# Reengineered POS System

Reengineered version of the legacy Java Swing POS system
([yangzai/unit1-ca](https://github.com/yangzai/unit1-ca)), rebuilt as a layered,
testable application. Same features as the legacy system: login, checkout with
member discounts and loyalty points, categories, members, products, inventory /
purchase orders, discounts and reports.

## Technology stack

| Concern | Choice | Why |
|---|---|---|
| Language | Java 17 | Same language as legacy → direct old-to-new mapping, team expertise, records/pattern matching reduce boiler-plate |
| UI | Swing | Preserves the legacy look and workflow for store keepers (no retraining); UI is now a thin layer and could be swapped |
| Database | SQLite (sqlite-jdbc) | Embedded relational DB: no server to install on a shop PC, ACID transactions, real SQL schema with keys/constraints |
| Data access | Plain JDBC behind Repository interfaces | Small app, transparent SQL; interfaces allow in-memory repositories for tests |
| Build / tests | Maven, JUnit 4 | Standard, reproducible build |
| Config | `application.properties` | Loyalty rates, discount codes and DB URL without recompiling |

## Architecture

```
pos.ui          Presentation  - Swing views, ListTableModel (Observer), Forms
   |  calls
pos.service     Business logic - services, Cart, PaymentSummary, LoyaltyPolicy,
   |                             DiscountEligibilityRule (Strategy), EventBus
   |  depends on interfaces
pos.repository  Data access   - repository interfaces, jdbc/ (SQLite), memory/ (tests)
pos.domain      Entities used by all layers (no Swing, no SQL)
pos.config      AppConfig + Database (Singletons)
pos.App         Composition root (wires everything)
```

Dependencies only point downwards; there are no package cycles and Swing is used
only in `pos.ui`. Diagrams: `docs/diagrams/`.

## Run

```bash
# 1. From the repository root: build the database from the legacy data (Data Restructuring)
python database/migrate.py data-sample pos.db

# 2. Run the application
cd pos-reengineered
mvn compile exec:java          # login: Stacy / Dean56s   or   Johny / A12ysd45

# 3. Service-layer tests (no database needed)
mvn test
```

Member IDs to try at checkout: `F42563743156` (existing member, 150 points),
`R64565FG4` (first purchase → 20% discount). Product IDs: `CLO/1`, `MUG/1`, `SNA/1` ...

## Project layout

```
src/main/java/pos/...            application code (see Architecture)
src/main/resources/application.properties   configuration (DB path, loyalty rates, discount codes)
src/test/java/pos/service                   service / business-logic tests
../database/schema.sql, ../database/migrate.py   normalised schema + migration (Data Restructuring)
../Docs                                     diagrams
```
