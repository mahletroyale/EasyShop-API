# EasyShop API

A RESTful Java backend powering a full-stack e-commerce application with
inventory management, order processing, product recommendations,
return management, and AI-assisted shopping.

**Frontend Repository:**
[EasyShop-Web](https://github.com/mahletroyale/EasyShop-Web)

## Overview

EasyShop API was developed as part of my Java capstone project. I extended
the original course starter to support a more comprehensive e-commerce
experience, focusing on database integration, business logic,
authentication, automated testing, and intelligent shopping features.

The application follows a layered architecture that separates
HTTP requests, business logic, and database operations.

## Core Features

### E-Commerce

- Product and category management
- Product search and filtering
- Shopping cart management
- Customer registration and authentication
- Customer profile management
- Order placement, order history, and receipts

### Advanced Shopping Features

- Inventory availability tracking
- Back-in-stock subscriptions
- Return eligibility validation
- Administrator approval and rejection of returns
- Simulated refund calculation and recording
- Persistent return decision notifications
- Protection against duplicate refunds

### Intelligent Product Discovery

- Market-basket association-based recommendations
- Related-product suggestions
- Catalog-grounded AI shopping assistance
- Database-based price, category, and availability filtering
- Store policy question answering

## Technology Stack

| Technology | Purpose |
|---|---|
| Java | Backend development |
| Spring Boot | REST API framework |
| Spring Security | Authentication and authorization |
| JWT | Token-based authentication |
| Spring Data JPA | Database access |
| Hibernate | Object-relational mapping |
| MySQL | Relational database |
| Ollama | Local large language model integration |
| Maven | Dependency management and builds |
| JUnit 5 | Automated testing |
| Mockito | Unit test mocking |
| H2 | Test database |

## Application Architecture

```mermaid
flowchart LR
    Client[EasyShop Web]
    Controller[REST Controllers]
    Service[Business Services]
    Repository[JPA Repositories]
    Database[(MySQL Database)]
    AI[Local Ollama Model]

    Client -->|REST API / JSON| Controller
    Controller --> Service
    Service --> Repository
    Repository --> Database
    Service --> AI
```

### Architecture Layers

| Layer | Responsibility |
|---|---|
| Controllers | Receive HTTP requests and return API responses |
| Services | Implement business rules and application functionality |
| Repositories | Retrieve and persist database records |
| Models | Represent application entities |
| Security | Authenticate users and enforce access permissions |

## Key Business Rules

- Customers may request returns within 30 days of purchase.
- Customers can only access their own orders and return requests.
- Return decisions are restricted to administrators.
- Approved returns record the original purchase amount as a simulated
  refund, rather than using the product's current price.
- Database locking helps prevent duplicate return processing.
- Return notifications remain unread until acknowledged by the customer.
- Inventory is validated during checkout.

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/register` | Register a customer |
| POST | `/login` | Authenticate a user |
| GET | `/products` | Retrieve or filter products |
| GET | `/products/{id}` | Retrieve a product |
| GET | `/categories` | Retrieve categories |
| GET | `/profile` | Retrieve the customer's profile |
| PUT | `/profile` | Update the customer's profile |
| GET | `/cart` | Retrieve the shopping cart |
| POST | `/cart/products/{productId}` | Add a product |
| PUT | `/cart/products/{productId}` | Update item quantity |
| DELETE | `/cart` | Clear the shopping cart |
| POST | `/orders` | Place an order |
| GET | `/orders` | Retrieve order history |
| GET | `/orders/{id}` | Retrieve order details |
| POST | `/returns` | Submit a return request |
| GET | `/returns` | Retrieve customer returns |
| GET | `/returns/admin` | Retrieve all returns as an administrator |
| PUT | `/returns/{returnId}/status` | Review a return request |
| PUT | `/returns/{returnId}/notification/read` | Mark a return update as read |
| GET | `/stock-alerts` | Retrieve stock subscriptions |
| POST | `/stock-alerts/{productId}` | Subscribe to stock notifications |
| DELETE | `/stock-alerts/{alertId}` | Remove a stock subscription |
| GET | `/recommendations/{productId}` | Retrieve recommendations |
| POST | `/assistant/ask` | Ask the AI shopping assistant |

## AI Shopping Assistant

The assistant integrates a locally hosted Ollama model with verified
product information retrieved from the EasyShop database.

Rather than relying entirely on generated responses, the application
applies deterministic filtering to straightforward catalog questions
involving price, category, and stock availability.

More conversational questions are sent to the model with relevant
catalog context. This approach reduces inaccurate recommendations while
allowing customers to interact naturally with the shopping assistant.

Generated responses are not guaranteed to be error-free. The database
remains the authoritative source of product information.

## Database

The MySQL database stores:

- Users and customer profiles
- Products and categories
- Shopping carts
- Orders and order line items
- Return requests and refund information
- Stock notification subscriptions

## Installation and Setup

### Prerequisites

- JDK 17 or newer, compatible with the version specified in `pom.xml`
- MySQL
- Git
- Maven Wrapper, included in the repository
- Ollama, for AI-generated shopping assistance

### 1. Clone the repository

```bash
git clone https://github.com/mahletroyale/EasyShop-API.git
cd EasyShop-API
```

### 2. Initialize the database

For a fresh installation, execute:

```bash
mysql -u root -p < database/create_database_easyshop.sql
mysql -u root -p < database/upgrade_advanced_shopping.sql
```

**Warning:** The initial database creation script drops and recreates
the EasyShop database. Do not run it against an existing database
containing data you wish to keep.

For an existing installation, apply only the missing schema changes.

### 3. Configure the database connection

Configure your local database credentials in your environment or
IntelliJ run configuration.

```bash
export DB_USERNAME="root"
export DB_PASSWORD="your-local-password"
```

Do not commit personal credentials or production secrets to GitHub.

### 4. Configure Ollama

Install Ollama and download the local model:

```bash
ollama pull llama3.2:3b
```

Ensure the Ollama server is running. If necessary, start it:

```bash
ollama serve
```

The shopping assistant uses the local Ollama service for generated
responses.

### 5. Run the application

```bash
./mvnw spring-boot:run
```

The API will be available at:

```text
http://localhost:8080
```

Verify the products endpoint:

```bash
curl http://localhost:8080/products
```

## Testing

Run the complete automated test suite:

```bash
./mvnw clean test
```

### Final Test Results

```text
Tests run: 47
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

The tests cover authentication, product and category management,
shopping cart operations, orders, recommendations, stock alerts,
return eligibility, refunds, and notification authorization.

## What I Learned

This project allowed me to apply and strengthen my understanding of:

- Object-oriented programming
- REST API design
- Layered software architecture
- SQL and relational database management
- Object-relational mapping
- Authentication and role-based authorization
- Transaction management and database locking
- Automated testing and debugging
- Generative AI integration and data-grounded responses
- Git branching, merging, and version control

## Project Limitations

EasyShop is an educational application intended for local demonstration.

- Payment processing and refunds are simulated.
- Products are not actually shipped.
- Notifications are delivered within the application.
- AI-generated answers may be imperfect.
- Local development security settings and seeded accounts must be
  replaced before any production deployment.

## Author

**Mahlet Ayele**

[GitHub Profile](https://github.com/mahletroyale)
