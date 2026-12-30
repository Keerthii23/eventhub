# EventHub

EventHub is a full-stack event discovery, registration, and ticket-management platform. It is designed around clear domain boundaries, secure role-based access, and reliable booking workflows.

## Product goals

- Help attendees discover and register for events.
- Give organizers tools to publish and manage events.
- Provide administrators with platform oversight and reporting.
- Support verifiable tickets and a future payment-provider integration.

## Planned technology

- Frontend: React, TypeScript, and Tailwind CSS
- Backend: Java and Spring Boot
- Persistence: MySQL with Spring Data JPA
- Security: Spring Security and JWT
- Quality: JUnit 5, Mockito, and GitHub Actions
- API documentation: OpenAPI

## Architecture principles

The backend will use a modular monolith with controller, service, repository, entity, DTO, mapper, validation, security, and exception layers. Business rules belong in services; controllers remain thin; persistence concerns stay in repositories.

## Development approach

Work is organized into focused feature branches and pull requests. Each change should have a clear purpose, tests where applicable, and documentation for user-visible behavior. Integrations such as payments and email will be introduced behind explicit interfaces so local development does not require production credentials.

## Project status

The repository has been initialized. The first implementation milestone establishes the project structure, engineering standards, and continuous-integration baseline.