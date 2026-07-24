# No Spring App

A lightweight ERP backend built with Java 21 and Javalin, without Spring Boot.

> This project is currently under development and is not ready for production use.

## Overview

The goal of this project is to build a modular ERP application using a lightweight Java stack and hexagonal architecture.

The application is structured as a modular monolith. Each business module owns its domain, use cases, ports, and adapters.

Planned modules include:

- Users
- Suppliers
- Products
- Inventory
- Sales

## Technologies

- Java 21
- Maven
- Javalin 7
- Jackson
- H2 Database
- HikariCP
- Jdbi
- Flyway
- JUnit 5
- Mockito

## Architecture

The project follows hexagonal architecture principles:

```text
core/<module>
├── domain
├── application
│   ├── port
│   │   ├── in
│   │   └── out
│   └── service
└── adapter
    ├── in
    │   └── http
    └── out

 Main responsibilities:

domain: business entities and domain validation
application/port/in: use case contracts
application/port/out: infrastructure contracts
application/service: use case implementations
adapter/in/http: HTTP controllers, routes, and request DTOs
adapter/out: database and external service implementations
bootstrap: application startup and dependency composition
shared: reusable application and domain components

```
## Requirements
JDK 21
Maven 3.9 or newer


Running the Application

Run the application with Maven:

`mvn clean compile exec:java`