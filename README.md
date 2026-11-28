# Software Reengineering of a Legacy POS System

SE4001 Software Re-Engineering – FAST-NUCES

| Member | Roll no. | Phases |
|---|---|---|
| Aymen Akhtar (Member A) | 22i-2476 | Inventory Analysis, Document Restructuring, Data Restructuring |
| Amna Malik (Member B) | 22i-2715 | Reverse Engineering, Code Restructuring, Forward Engineering |

The legacy Java Swing POS system ([yangzai/unit1-ca](https://github.com/yangzai/unit1-ca)) was reengineered
into a layered Java 17 + SQLite application, following all six phases of the Software Reengineering Process Model.

## Repository layout

| Folder | Contents |
|---|---|
| `pos-reengineered/` | **Reengineered system** – Maven project, layered: `ui` → `service` → `repository` → `domain` |
| `database/` | Normalised schema (`schema.sql`) and migration script (`migrate.py`) |
| `data-sample/` | Legacy data files (`*.dat`), input of the migration |
| `src/`, `test/` | Legacy code (with Member A's refactorings A-R1–A-R3) and legacy tests |
| `Docs/` | Inventory, dependency diagram, ER diagram, Figures 1–5 (architecture and class diagrams) |

## How to run the reengineered system

Requirements: Java 17+, Maven, Python 3.

```bash
# 1. Build the database from the legacy data (run from the repository root)
python database/migrate.py data-sample pos.db

# 2. Start the application
cd pos-reengineered
mvn compile exec:java        # login: Stacy / Dean56s  or  Johny / A12ysd45

# 3. Run the service-layer tests (no database needed)
mvn test                     # 32 tests
```

Try checkout with member `F42563743156` and products `CLO/1`, `MUG/1`.

## Architecture

- **Presentation** (`pos.ui`): Swing views only (MVC), generic `ListTableModel` updated through an `EventBus` (Observer)
- **Business logic** (`pos.service`): all business rules; discount rules as Strategy classes
- **Data access** (`pos.repository`): Repository interfaces with SQLite (JDBC) and in-memory implementations
- **Configuration** (`pos.config`): `application.properties`, single database connection, atomic transactions

See the technical report for the full documentation.
