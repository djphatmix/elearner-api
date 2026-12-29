# Copilot instructions for elearner-api

## Project overview

elearner-api is a Spring Boot REST API for the e-Learner application. It ingests teacher notes into a local ChromaDB knowledge base (through the Python script in `../elearner-ai/ingest_notes.py`) and drafts quiz questions from that knowledge base. The codebase uses Java 17 (see `java.version` in `pom.xml`) and Maven, with Spring Boot 3.3.x. Base package: `ls.co.elearner`.

## Source of truth for the UI contract

The front end lives in the sibling repository `../elearner-ui`. Before you build a request payload, response DTO, or entity, read the relevant part of these files:

- `../elearner-ui/.github/specs.md`: the technical specification.
  - Section 4 (Domain model) and section 5 (Business rules) define entity attributes and validation.
  - Section 9 (Backend contract) defines each endpoint's path, request body, and response shape. Use its field names exactly (for example `{ firstName, lastName, email }`).
- `../elearner-ui/.github/requirements.md`: functional and non-functional requirements (NFR-* IDs). Check the rules and IDs that apply to the feature you are building.

Where the spec's field names differ from this file's naming rules, use this file's names (`emailAddress`, `contactNumber`) in Java code and in API request and response bodies. Never use `email` or `phone`. Other spec rules, routes, and business logic still apply as written, and any remaining conflicts should be noted in your summary.

## Project structure

Group code by feature, the same way lams-api groups code by feature under `co.ls.lams.api`. Each feature package holds its own layers:

```
src/main/java/com/example/elearner/
  config/                  shared Spring configuration and @ConfigurationProperties
  exception/               shared exception types and the global @RestControllerAdvice
  knowledgebase/repository/ access to the shared knowledge base (the Python ingestion script)
  utils/                   shared validation and cleaning helpers, with no state
  <feature>/               one package per feature, for example note or quiz
    controller/            @RestController classes, thin, HTTP only
    dto/                   request and response records
    service/               service interface (<Feature>Service) and implementation (<Feature>ServiceImpl)
    repository/            data access (Spring Data repositories, or a client for an external store)
    mapper/                conversion between entities or domain objects and DTOs
    entity/                JPA entities, when a feature persists data in a relational database
    enums/                 feature enums
```

- Create a new feature as a new package under `ls.co.elearner` with the layers it needs. Do not add classes to the flat `controller`, `dto` or `service` packages.
- Keep the feature's layers inside its own package. A controller depends on its feature's service. A service depends on its feature's repository and mapper. Features may call each other only through their service interfaces.
- Repositories are private to their feature. Only that feature's service implementation may inject its repository. A service in another feature must call the owning feature's service interface (for example `ProfileService`), never its repository. Do not inject another feature's repository, mapper or controller.
- `target/` is generated output. Do not edit it.

## Layer responsibilities

- Controllers: map HTTP to a service call. No business logic, no direct repository access.
- Services: business rules, validation of domain values, orchestration, and transaction boundaries.
- Repositories: persistence or external-store access only.
- Mappers: pure conversion methods, with no I/O. Every entity mapping and every DTO-to-entity conversion lives in the feature's `mapper/` class, as static methods such as `toEntity(request, ...)` and `toAdministratorEntity(...)`, following lams-api's `ProfileMapper`. Services call the mapper and do not set entity fields themselves. Services still own the business values (normalising login email addresses, hashing passwords, checking duplicates) and pass the results into the mapper. Mapper classes are `final` with a private constructor.
- DTOs: Java records. Requests use Bean Validation annotations and are validated with `@Valid` at the controller. Responses are records as well.

Pass one request DTO into a service method when several fields belong to one action, instead of many loose parameters.

## Spring Boot standards

- Target the current Spring Boot 3.x line and the `jakarta.*` namespace. Do not introduce `javax.*` imports.
- Use constructor injection with `final` fields. Do not use field injection (`@Autowired` on fields).
- Use `@ConfigurationProperties` records (or classes with constructor binding) for settings, as in `config/IngestProperties.java`. Do not read `@Value` strings scattered across classes.
- Return `ResponseEntity` only when the HTTP status or headers vary. Otherwise return the body directly.
- Report errors from the shared `@RestControllerAdvice` in `exception/ApiExceptionHandler.java`. Every error body is `{"status":"error","message":"..."}`, which the UI depends on, so keep that shape. Do not catch and swallow exceptions in controllers, and do not build ad hoc error bodies.
- Responses are `Map<String, Object>` for now. Service methods return entities or value objects, never response records. The controller maps the returned entity or value object to the response record, using the feature's mapper class (for example `AccountMapper.toCreateAccountResponse`).
- For outgoing HTTP calls, use `RestClient` (or `WebClient` if reactive). Do not add `RestTemplate` to new code.
- If JPA is added to a feature, keep `@Transactional` on the service implementation methods only. Do not put it on interface methods. When a method has both `@Override` and `@Transactional`, put `@Override` first, then `@Transactional` directly beneath it.
- When a repository query result is used in a way that needs a lazily-fetched parent entity (for example a `Learner` on `MedicalRecord`), add `@EntityGraph(attributePaths = "...")` to that repository method instead of eagerly fetching the association or accessing it inside an open session. Keep the association's `fetch = FetchType.LAZY` on the entity and only widen the fetch for the specific query that needs the parent loaded.
- Keep `java.version` as configured. Do not raise it without asking.

## Naming

- Use descriptive names for methods and variables. A reader should understand the purpose from the name alone.
  - Good: `generateQuizQuestionsForTopicAndGrade`, `uploadedNoteFilesRequiringReview`, `teacherSchoolIdentifier`.
  - Avoid: `process`, `handle`, `doIt`, `data`, `list`, `tmp`, `res`, `s`.
- Keep method names short. Name a method for the action and its main subject, and leave out qualifiers that the parameters or the class already make clear. For example, `createAccount` rather than `createAccountWithFirstAdministrator`. Put detail in variable names, not in method names.
- Contact fields are named `contactNumber` (phone number) and `emailAddress` (email address). These names are preferred everywhere: fields, parameters, record components, DTOs and TypeScript types. Do not use `phone` or `email` for these fields.
- Name every field, parameter, record component and local variable of a project type with the type name in lowerCamelCase. `AccountType type` must be `AccountType accountType`, and `LearnerGroupAllocation allocation` must be `LearnerGroupAllocation learnerGroupAllocation`. Variable names must be verbose, never shortened to a single word that drops the type. Getters and setters follow the field name, for example `getAccountType()`. The same applies to record components, and when a JSON key must stay the same, keep it with `@JsonProperty`.
  - For JDK and library types (`String`, `UUID`, `Instant`, `BCryptPasswordEncoder`), use a descriptive name instead, for example `createdAt` or `passwordEncoder`.
  - Keep names simple. A variable that holds one value of a project type takes the type name alone, without qualifiers such as `saved`, `created` or `new`: `Account account`, not `Account savedAccount`. Add a qualifier only when two values of the same type are in scope, for example `Account sourceAccount` and `Account targetAccount`.
- Do not use `var`. Declare every local variable with its explicit type, for example `List<QuizQuestion> generatedQuizQuestions = ...;`.
- Do not create local variables for simple expressions. Pass the expression directly, for example `Instant.now()` rather than `Instant createdAt = Instant.now();`, even when it is used more than once. Keep a local only when the expression is complex or needs a name to be understood.
- Classes: `PascalCase`. Packages: lowercase and always singular, for example `note` and `quiz`, never `notes` or `quizzes`.
- DTO response names are always singular, even when the response holds a list or several items. Use `AccountResponse` rather than `AccountsResponse`, and `AccountDetailResponse` rather than `AccountDetailsResponse`.
- Name a phone number field, parameter or record component `contactNumber`, never `phone`. Name an email address field, parameter or record component `emailAddress`, never `email`.
- Name service implementations `<Feature>ServiceImpl`, matching lams-api.
- Constants: `UPPER_SNAKE_CASE`, as in `NoteServiceImpl`.

## Validation and security

- Validate every external input before it reaches business logic. Fail with a clear, domain-specific exception.
- Never build shell commands from raw input. Use argument lists with `ProcessBuilder`, as `KnowledgeBaseRepository` does.
- Keep secrets (for example the OpenAI key) in environment variables. Never commit them to source or to `application.yml`.
- Note that the current `/api/notes` and `/api/quizzes` endpoints have no authentication. Do not expose new endpoints without an access check, and do not weaken the existing ones.

## Endpoint paths and security rules

- Name lookup routes as `/{resource}/profile/{id}` or `/{resource}/{id}/...`. Do not use `by-` in paths (no `/by-profile/`).
- Never use `me` in URL paths (for example `/api/learners/me/timetable`). Use the database id of the resource instead (for example `/api/learners/{learnerId}/timetable`). The UI resolves that id first, usually through a lookup such as `/api/learners/profile/{profileId}`. Do not use the profile id, the account id, or the JWT claims as a substitute for the database id.
- `SecurityConfig` rules are matched in order. Put a specific rule (for example `GET /api/learners/*/timetable`) before any broad rule such as `GET /api/learners/**`. A broad rule that comes first makes the specific rule useless and returns 403.
- A new or changed endpoint that a non-staff user calls must check ownership in the service. Staff roles may read any record, and other callers may read only their own record. Throw `ApiException` for 403 and 404, because `ResponseStatusException` is not mapped by `ApiExceptionHandler` and returns 500.
- Before you report an endpoint as done, call it over HTTP as each role that uses it (log in first). Confirm the expected 200 for the owner and 403 for another user. Do not rely on compile success alone.

## Coding style

- Follow the existing formatting: four-space indentation, one top-level class per file, imports without wildcards.
- Only comment code that needs a bit of clarification. Do not comment obvious code. Do **not** add a Javadoc or comment above any type declaration (class, record, enum, or interface), and do **not** add Javadoc or comments inside an interface (above the interface itself or above any of its method declarations); the type and method names should be self-explanatory.
- Place private helper methods at the end of the class, after all public and package-private methods.
- Do not call `.trim()` on request payload fields. `config/StringSanitizer.java` trims every incoming string and converts blank values to null before they reach the service, so the service can use the value as received.
- Partial updates: always use `ls.co.elearner.util.UpdateUtils.setIfPresent(value, setter)` instead of writing `if (value != null) { entity.setX(value); }` blocks. Pass the setter as a method reference (for example `profile::setFirstName`). When the update needs extra logic (such as the email uniqueness check), wrap that logic in a lambda passed as the setter. `TeacherServiceImpl.updateTeacher` is the reference example.
- Keep changes focused. Do not reformat or rename unrelated code.
- Make only the changes that were requested. Do not add features, options or refactoring that the request did not ask for. If a requirement has a gap or an unclear choice, ask the user before deciding; do not assume.

## Testing and verification

- Put tests in `src/test/java` under the same feature package as the production class.
- Write focused tests for service behaviour and controller contracts (for example with `@WebMvcTest` for controllers and plain unit tests for services). Test behaviour that the change introduces or fixes.
- Always use JDK 21 for Maven commands and for running the API. Do not use JDK 23 (the default Homebrew JDK here): Lombok 1.18.34 under Spring Boot 3.3.5 fails to compile on it. Set `JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home` before running Maven, for example `JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home ./mvnw test`.
- Run `./mvnw test` (or `mvn test`) before considering a task complete. Use `./mvnw spring-boot:run` to start the API locally, with the JDK 21 `JAVA_HOME` above.
