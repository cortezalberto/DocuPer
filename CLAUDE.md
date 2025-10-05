# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

JPA Hospital Management System - A Java application demonstrating advanced JPA/Hibernate concepts for managing hospital operations including patients, doctors, departments, appointments, and medical records.

**Educational Context:**
- University Project: Universidad Tecnológica Nacional (UTN) - Argentina
- Course: Tecnicatura Universitaria en Programación - Programación y Paradigmas Orientado a Objetos
- Complexity: High (15-20 hours estimated)
- Evaluation: Two rubrics available (`rubrica.json` for JPA version, `rubricaanterior.json` for pure Java/POO version)

**Tech Stack:**
- Java 8+ with Jakarta Persistence API (JPA) 3.1.0
- Hibernate ORM 6.4.4
- H2 Database (file-based: `./data/hospidb`)
- Lombok 1.18.38 for boilerplate reduction
- Gradle build system
- UTF-8 encoding (configured in build.gradle)

## Build Commands

```bash
# Build the project
./gradlew build

# Run the application
./gradlew run

# Clean build artifacts and database (fresh start)
./gradlew clean
rmdir /s /q data  # Windows - removes H2 database files
rm -rf data       # Linux/Mac - removes H2 database files

# Run tests
./gradlew test

# Run specific test class
./gradlew test --tests "ClassName"

# Build with dependency info
./gradlew build --info
```

**Windows Commands:**
```cmd
gradlew.bat build
gradlew.bat run
```

## Database Configuration

The application uses H2 file-based database configured in `src/main/resources/META-INF/persistence.xml`:
- **Persistence Unit:** `hospital-persistence-unit`
- **Database URL:** `jdbc:h2:file:./data/hospidb`
- **Schema Strategy:** `hibernate.hbm2ddl.auto=update` (auto-creates/updates schema)
- **SQL Logging:** Enabled with formatting (`hibernate.show_sql=true`)

## Architecture & Design Patterns

### Domain Model Hierarchy

**Core Entities:**
- `Persona` (abstract @MappedSuperclass) - Base class for people with common attributes (DNI, name, blood type)
  - `Medico` (extends Persona) - Doctors with specialty and professional license (Matricula)
  - `Paciente` (extends Persona) - Patients with medical history
- `Hospital` - Root aggregate managing departments and patients
- `Departamento` - Medical departments with specialty and assigned doctors
- `Sala` - Rooms/consultation spaces within departments
- `Cita` - Medical appointments linking patients, doctors, and rooms
- `HistoriaClinica` - Patient medical records (diagnoses, treatments, allergies)

### Key Design Patterns

1. **Aggregate Root Pattern (DDD):** `Hospital` acts as the root aggregate maintaining consistency across departments and patients

2. **Value Object Pattern:** `Matricula` is an embeddable value object for professional licenses with format validation (MP-XXXXX)

3. **SuperBuilder Pattern:** Used in `Persona` hierarchy to enable fluent builder inheritance from abstract base classes

4. **Service Layer Pattern:** `CitaService` interface with `CitaManager` implementation encapsulates business logic for appointment scheduling
   - Uses in-memory indexes (ConcurrentHashMap) for efficient queries
   - Maintains indexes: citasPorPaciente, citasPorMedico, citasPorSala
   - Thread-safe with ConcurrentHashMap but programarCita() is not atomic
   - **IMPORTANT:** CSV persistence methods (`guardarCitas()`/`cargarCitas()`) are currently empty stubs - the JPA version uses database persistence exclusively

5. **Factory Method:** `Departamento.crearSala()` - Encapsulates sala creation with automatic bidirectional linking

6. **Bidirectional Relationships:** All entity relationships maintain bidirectionality through helper methods:
   - `Hospital.agregarDepartamento(Departamento)` - Sets both sides of the relationship
   - `Departamento.agregarMedico(Medico)` - Maintains consistency
   - `Paciente.addCita(Cita)`, `Medico.addCita(Cita)`, `Sala.addCita(Cita)` - Updates both entities

### Entity Relationship Guidelines

**Always use helper methods to maintain bidirectional consistency:**
```java
// CORRECT - maintains bidirectional relationship
hospital.agregarDepartamento(departamento);
departamento.agregarMedico(medico);

// INCORRECT - breaks bidirectional consistency
departamento.setHospital(hospital); // Don't use setters directly
```

**Cascade and Orphan Removal:**
- Most OneToMany relationships use `cascade = CascadeType.ALL, orphanRemoval = true`
- ManyToOne relationships in `Cita` use `cascade = {CascadeType.PERSIST, CascadeType.MERGE}`

## Business Rules & Validations

### Appointment (Cita) Validation Rules

When creating appointments via `CitaManager.programarCita()`, the following validations are enforced:

1. **Temporal:** No appointments in the past
2. **Cost:** Must be greater than zero
3. **Specialty Match:** Doctor's specialty must match the department of the assigned room
4. **Doctor Availability:** 2-hour buffer between appointments for the same doctor
5. **Room Availability:** 2-hour buffer between appointments in the same room

### Data Validation

- **DNI Format:** 7-8 numeric digits (validated in `Persona.validarDni()`)
- **Matricula Format:** "MP-" followed by 4-6 digits (validated in `Matricula` constructor)
- **Null Checks:** All required fields validated in constructors using `Objects.requireNonNull()`
- **String Validation:** Non-null and non-empty checks in `validarString()` methods

## Critical Implementation Notes

### Lombok with JPA

**SuperBuilder + Custom Constructor Issue:**
```java
// In Medico.java - @Builder.Default doesn't work with @SuperBuilder
@OneToMany(...)
@lombok.Builder.Default
private List<Cita> citas = new ArrayList<>();

// CRITICAL: Must explicitly initialize in constructor
protected Medico(MedicoBuilder<?, ?> builder) {
    super(builder);
    this.citas = new ArrayList<>();  // Required - otherwise NullPointerException
}
```

### Bidirectional Relationship Pattern

All collection relationships provide:
- **Public immutable getter:** `Collections.unmodifiableList()`
- **Package-private mutable getter:** `getInternalXxx()` for relationship maintenance
- **Public add method:** `agregarXxx()` or `addXxx()` that maintains both sides

### Historia Clínica Auto-Generation

**CRITICAL:** Each `Paciente` automatically creates its `HistoriaClinica` in the constructor:
```java
// ✅ CORRECT: Use the auto-generated historia
Paciente paciente = Paciente.builder()...build();
HistoriaClinica historia = paciente.getHistoriaClinica();  // Already exists
historia.agregarDiagnostico("Diabetes tipo 2");

// ❌ INCORRECT: Creating new historia violates UNIQUE constraint
HistoriaClinica nueva = HistoriaClinica.builder()
    .paciente(paciente)  // ERROR: paciente already has historia
    .build();
```

The historia number format is auto-generated as: `HC-{DNI}-{timestamp}`

### CSV Serialization

`Cita` entity includes CSV serialization methods for compatibility with the pure Java version:
- **Format:** `dniPaciente,dniMedico,numeroSala,fechaHora,costo,estado,observaciones`
- **Critical:** Commas in observations are replaced with semicolons to avoid delimiter conflicts
- Methods: `toCsvString()` for serialization, `fromCsvString()` for deserialization
- **Note:** In the JPA version, `CitaManager.guardarCitas()` and `cargarCitas()` are empty stubs - use EntityManager for persistence instead

## Running the Application

The `Main.java` class demonstrates the full workflow:

1. **Initialize Data:** Creates hospital with departments, doctors, patients, rooms, and appointments
2. **Query Data:** Shows all entities using JPQL queries
3. **Update Data:** Changes appointment statuses
4. **Statistics:** Generates reports (doctors by specialty, appointments by status)

**Persistence Unit Initialization:**
```java
EntityManagerFactory emf = Persistence.createEntityManagerFactory("hospital-persistence-unit");
EntityManager em = emf.createEntityManager();
```

## Entity Manager Usage Patterns

**Transaction Pattern:**
```java
em.getTransaction().begin();
try {
    // Persist/merge operations
    em.persist(entity);
    em.getTransaction().commit();
} catch (Exception e) {
    em.getTransaction().rollback();
    throw e;
}
```

**JPQL Queries:**
```java
TypedQuery<Medico> query = em.createQuery(
    "SELECT m FROM Medico m WHERE m.especialidad = :esp", Medico.class);
query.setParameter("esp", EspecialidadMedica.CARDIOLOGIA);
List<Medico> medicos = query.getResultList();
```

## Enums

- `EspecialidadMedica` - Medical specialties (CARDIOLOGIA, NEUROLOGIA, PEDIATRIA, TRAUMATOLOGIA, GINECOLOGIA, UROLOGIA, OFTALMOLOGIA, DERMATOLOGIA, PSIQUIATRIA, MEDICINA_GENERAL, CIRUGIA_GENERAL, ANESTESIOLOGIA)
- `EstadoCita` - Appointment states (PROGRAMADA, EN_CURSO, COMPLETADA, CANCELADA, NO_ASISTIO)
- `TipoSangre` - Blood types (A_POSITIVO, A_NEGATIVO, B_POSITIVO, B_NEGATIVO, AB_POSITIVO, AB_NEGATIVO, O_POSITIVO, O_NEGATIVO)

## Database Management

### Database Location
The H2 database files are stored in:
- **Location:** `./data/hospidb.mv.db` (created automatically on first run)
- **Delete to reset:** Remove `./data/` directory to reset the database

### Common Database Issues

**Problem: Unique constraint violation (e.g., duplicate DNI)**
```
ERROR: Violación de indice de Unicidad o Clave primaria: "PUBLIC.UK_S6HKFX3EKK3YDEDDLRTLIIM3_INDEX_6 ON PUBLIC.MEDICOS(DNI NULLS FIRST)"
```
**Solution:** The database persists between runs due to `hibernate.hbm2ddl.auto=update`. Delete the database:
- Windows: `rmdir /s /q data`
- Linux/Mac: `rm -rf data`
- Then run the application again

**Problem: Schema changes not reflected**
**Solution:** Either:
1. Delete the database (recommended for development)
2. Change `persistence.xml`: `hibernate.hbm2ddl.auto=create-drop` (recreates schema on each run)

### Database Strategy Options
In `src/main/resources/META-INF/persistence.xml`:
- `update` - Updates schema, keeps data (default)
- `create` - Recreates schema on startup, drops data
- `create-drop` - Creates on startup, drops on shutdown
- `validate` - Only validates schema, no changes

## Important Project Files

### Core Application
- **Main application:** `src/main/java/org/example/Main.java` - Demonstrates full workflow
- **JPA configuration:** `src/main/resources/META-INF/persistence.xml` - Hibernate settings
- **Service layer:** `src/main/java/org/example/servicio/CitaManager.java` - Business logic
- **Entities:** `src/main/java/org/example/entidades/` - Domain model (12 classes)

### Documentation & Evaluation
- **README:** `README.md` - Comprehensive documentation with examples and domain context
- **User Stories:** `HISTORIAS_USUARIO.md` - 32 stories across 9 modules with acceptance criteria
- **JPA Rubric:** `rubrica.json` - Automated evaluation for JPA/Hibernate version (100 pts, n8n integration)
- **POO Rubric:** `rubricaanterior.json` - Evaluation for pure Java version (v2.0 with StringValidator)

### Configuration
- **Build:** `build.gradle` - Dependencies and UTF-8 encoding configuration
- **Project Instructions:** `CLAUDE.md` - This file

## Testing Approach

When adding functionality:
1. Add business logic to service layer (`CitaService` implementations)
2. Validate entities in constructors (null checks, format validation)
3. Use builder pattern for entity construction with `@SuperBuilder` for inheritance
4. Always maintain bidirectional relationships through helper methods
5. Test with `Main.java` or add JUnit tests in `src/test/java`

## Automated Evaluation

The project includes **two evaluation rubrics**:

### 1. JPA/Hibernate Version (`rubrica.json`)
For automated grading via n8n workflows of the current JPA implementation:

**Evaluation Categories (100 points total):**
- Architecture & Design (25 pts): Entity structure, inheritance, relationships, value objects
- Persistence Configuration (20 pts): persistence.xml, cascading, transactions
- Lombok & Builders (15 pts): @SuperBuilder usage, annotation correctness
- Validations (15 pts): DNI, Matricula, business rules in CitaService
- JPQL Queries (10 pts): TypedQuery usage, functional queries
- Functionality (10 pts): Auto-generated HistoriaClinica, bidirectional helpers
- Compilation (5 pts): Build success, execution validation

**N8N Integration:** Uses regex pattern matching on source files and Gradle command execution.

### 2. Pure Java/POO Version (`rubricaanterior.json`)
Alternative evaluation for pure Java implementation without JPA (v2.0):

**Evaluation Categories (100 points total):**
- Domain Entities (25%): 12 classes (Persona abstract, Medico, Paciente, Hospital, Departamento, Sala, Cita, HistoriaClinica, Matricula) + 3 enums
- Business Logic - Service Pattern (20%): CitaService interface + CitaManager with ConcurrentHashMap indexing
- Validations & Rules (20%): Date validation, cost, 2-hour availability buffer (Duration.between()), specialty match, DNI/Matricula formats
- Design Patterns (15%): Service, Strategy (enums), Template Method (Persona), Manager, Utility (StringValidator v2.0)
- Entity Relationships (10%): Bidirectional associations with helper methods
- CSV Persistence (10%): Serialization/deserialization with toCsvString/fromCsvString
- Main Demo (15%): Complete workflow demonstration without errors
- Code Quality (5%): DRY principle, encapsulation, Collections.unmodifiableList()

**Critical v2.0 Requirements:**
- StringValidator utility class (DRY - eliminates ~50 lines duplicate code)
- Duration.between().toMinutes() for availability (NOT compareTo() which is a bug)
- DisponibilidadTest suite (6 automated tests must pass)
- Collections.unmodifiableList() without unnecessary ArrayList copy

**Mandatory Fail Conditions:**
- Persona not abstract → max 40%
- Missing CitaService interface → max 50%
- CitaManager doesn't implement CitaService → max 50%

**Penalties:**
- -20% Main doesn't execute without errors
- -15% Missing 3+ required entities
- -10% No CSV persistence or incorrect availability algorithm
- -5% Code duplication (no StringValidator)

## Code Documentation Note

**IMPORTANT:** All Javadoc comments have been removed from entity classes per project requirements. The code is self-documenting through:
- Clear naming conventions
- Design pattern implementations
- Business rule validations in code
- Comprehensive README.md and HISTORIAS_USUARIO.md

When modifying entities, **do NOT add Javadoc comments**. Keep code clean and focused on implementation.

## Project Versions Comparison

This project exists in **two versions** with different technical approaches:

### Current Version: JPA/Hibernate (this repository)
**Persistence:** Database-driven with JPA annotations
- Uses `@Entity`, `@Id`, `@GeneratedValue`, `@ManyToOne`, `@OneToMany`, etc.
- H2 file-based database (`./data/hospidb.mv.db`)
- `persistence.xml` configuration
- EntityManager for CRUD operations
- JPQL for queries
- Automatic schema generation (hibernate.hbm2ddl.auto)
- Lombok `@SuperBuilder` for entity construction
- No CSV persistence (database handles it)

**Key Features:**
- Aggregate Root pattern with Hospital entity
- Value Object pattern with @Embeddable Matricula
- Cascade operations and orphanRemoval
- Transactional operations (begin/commit/rollback)
- Bidirectional JPA relationships with mappedBy

### Alternative Version: Pure Java/POO (v2.0)
**Persistence:** File-based with manual CSV serialization
- No JPA annotations - plain Java classes
- CSV file persistence via `CitaManager.guardarCitas()` / `cargarCitas()`
- Manual serialization: `Cita.toCsvString()` / `fromCsvString()`
- In-memory data structures (List, Map)
- No database dependency

**Key Features (v2.0 improvements):**
- **StringValidator** utility class (util/ package) - Centralizes DNI, Matricula, string validations
- **DisponibilidadTest** test suite (test/ package) - 6 automated tests for availability logic
- **Duration.between().toMinutes()** - Fixed bug (was using compareTo() incorrectly)
- **Optimized unmodifiableList** - No unnecessary ArrayList copy
- Service pattern with CitaService interface + CitaManager implementation
- ConcurrentHashMap for O(1) queries (citasPorPaciente, citasPorMedico, citasPorSala)

### When to Use Each Version

**Use JPA/Hibernate version when:**
- Learning JPA/Hibernate ORM concepts
- Need database persistence with ACID guarantees
- Want automatic schema management
- Require complex queries (JPQL, Criteria API)
- Building production-ready applications
- Evaluation focuses on ORM and database skills

**Use Pure Java version when:**
- Learning core OOP principles without framework complexity
- Need lightweight solution without database setup
- Want full control over serialization format
- Evaluation focuses on design patterns and algorithms
- Teaching Service pattern, Strategy pattern, Template Method
- Demonstrating DRY principle and code quality

Both versions implement the **same domain model** and **business rules** but differ in persistence strategy and technical dependencies.