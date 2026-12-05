# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Stack

Spring Boot 3.5 on Java 21, Maven, server-rendered Thymeleaf with Bootstrap 5.3 and Bootstrap Icons, served as webjars (no CDN), MySQL with Flyway, Spring Security, and Lombok.

## Commands

Use `mvn`: `./mvnw` does not work because the `.mvn/wrapper` directory is missing.

```bash
mvn -B verify                                   # compile + tests + package -> target/techstore.jar (same as CI)
mvn test -Dtest=TechstoreApplicationTests                       # one test class
mvn test -Dtest=TechstoreApplicationTests#accountIsLockedAfterRepeatedFailures   # one test method
mvn spring-boot:run -Dspring-boot.run.profiles=local            # run against local MySQL (localhost:3306/tech_store, root/rootroot)
cp .env.example .env && mvn -B verify && docker-compose up --build -d   # full stack; MySQL on 127.0.0.1:3308
```

The project has no linter or formatter.

## Architecture

The code is organized by feature package under `com.cwa.techstore`, not by layer:
- `product/`: entity, repository, service, form DTO, sort enum and controller.
- `user/`: accounts, roles, lockout, first administrator, admin and profile controllers.
- `config/`: `SecurityConfig` and `AppProperties` (the `app.*` record).
- `web/`: home and login routes, plus view helpers. `CurrentUserAdvice` exposes `currentUser` to every view, and the `@dates` bean formats dates in views.
- `common/`: exceptions, `Flash` and `PageLinks`.

Conventions that apply across the code:
- **Forms vs entities:** Controllers bind `*Form` DTOs with `@Valid` and never bind entities. Services copy the fields onto entities.
- **Transactions:** Services are `@Transactional(readOnly = true)` at class level, and each write method adds `@Transactional`. Updates rely on dirty checking, with no `save()` call. `spring.jpa.open-in-view` is off, so load everything a view needs inside the service.
- **Errors:**
  - Business-rule violations: services throw `FieldConflictException(field, message)` or `OperationNotAllowedException`. Controllers catch these and map them to `BindingResult` field errors (code `conflict`) or to a `formError` model attribute, then re-render the form.
  - Missing data: `NotFoundException` has `@ResponseStatus(404)` and renders `templates/error/404.html`.
- **Post/redirect/get:** A successful write redirects and sets a message with `Flash.success/error`. The message lands in the flash attributes `flashSuccess` or `flashError`, which the layout renders.
- **Normalization:** Usernames and emails are stored trimmed and lower-cased (`UserService.normalize`). Users can sign in with either one (`findByLogin`). LIKE searches escape `%`, `_` and `\`.
- **Views:** All templates use `fragments/layout.html` plus `fragments/components.html`. The Content Security Policy is strict (`script-src 'self'`, `style-src 'self'`), so templates cannot use inline `<script>`, inline `style` attributes or inline event handlers. Put JS in `static/js/app.js` and CSS in `static/css/app.css`.

### Security model (`config/SecurityConfig`)
- **Roles:** `ADMIN`, `MANAGER` and `VIEWER`.
  - `/admin/**` is ADMIN only.
  - Product writes (GET `/products/new` and `/products/*/edit`, and every POST under `/products`) are ADMIN or MANAGER. They are enforced both in the filter chain and with `@PreAuthorize`, so keep the two in sync.
- **State changes are POST-only** and need a CSRF token. Delete is `POST /…/{id}/delete`.
- **Actuator:** Only `health` and `info` are exposed. Every other endpoint is `denyAll`.
- **Lockout:** `LoginAttemptListener` reacts to authentication events and counts failed sign-ins. After `app.login.max-failed-attempts` failures, the account is locked for `app.login.lock-duration`. Locked and disabled sign-ins redirect to `/login?locked` and `/login?disabled`.
- **Session expiry:** A `SessionRegistry` tracks sessions. `UserService.expireSessions` ends another user's sessions right away when an admin changes their role, disables them, resets their password or deletes them.
- **Admin guards:** Admins cannot change their own role, disable or delete themselves, or remove the last active admin.
- **First administrator:** `InitialAdminCreator` creates it when the user table is empty, from `APP_ADMIN_*`. If `APP_ADMIN_PASSWORD` is empty, it generates a random password and logs it once.

### Database
- **Flyway owns the schema:** Migrations live in `db/migration` (`V{n}__*.sql`), and Hibernate runs with `ddl-auto: validate`. Every entity change needs a new migration: never edit an applied one.
- **Legacy databases:** `baseline-on-migrate` with `baseline-version: 1` lets a database that the old Hibernate `ddl-auto` created upgrade in place.
- **Sample data:** `db/seed/R__seed_dev_products.sql` (a repeatable migration) runs only with the `local` and `dev` profiles, which add `classpath:db/seed` to `spring.flyway.locations`.
- **Profiles:** `application.yaml` holds the shared settings and reads its env vars. `local`, `dev` and `prod` only override what differs.

### Tests
- **Single test class:** `TechstoreApplicationTests` is one `@SpringBootTest` + MockMvc integration class. It runs with profile `test` and is `@Transactional`, so each test rolls back.
- **Database:** The `test` profile uses in-memory H2 in MySQL mode with **Flyway disabled** and `ddl-auto: create-drop`. Migrations are therefore not exercised by tests: check SQL against MySQL by hand.
- **Admin:** The test admin password is `admin-test-password`.
- **Patterns:** Use `@WithMockUser(roles=…)` for role checks, and add `.with(csrf())` on every POST.

## CI/CD and deployment

`.github/workflows/ci-cd.yml` runs `mvn -B verify` on pushes and pull requests to `develop`. Only on a push to `develop`, it copies the jar, `Dockerfile`, `docker-compose.yml` and `.dockerignore` over SCP to `/opt/techstore` on the VPS. There it runs `docker-compose up --build -d`, which needs an existing `/opt/techstore/.env`.

The Dockerfile only packages the prebuilt `target/techstore.jar`: build the jar before `docker-compose up --build`. The default branch is `master`, but CI and deployment are tied to `develop`.

`.env`, `github-deploy-key` and `github-deploy-key.pub` are in the repository root and gitignored: never stage them.
