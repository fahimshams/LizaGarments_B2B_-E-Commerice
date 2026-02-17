```markdown
# Architecture Overview

## Architecture Style

Modular Monolith (Startup Phase)
Evolves to Microservices (Enterprise Phase)

## High-Level Components

- Product Module
- Category Module
- Cart Module
- Order Module
- User/Auth Module
- AI Module
- Common Utilities

## Layered Structure

Controller
→ Service
→ Repository
→ Database

AI Layer:
Controller
→ Service
→ AIService
→ Anthropic Client

## Future Enterprise Split

- product-service
- order-service
- ai-service
- user-service

## Security Architecture

Authentication and Authorization are handled using Spring Security with JWT.

Flow:

Client
→ Security Filter (JWT validation)
→ SecurityContext
→ Controller
→ Service

Components:

- AuthController
- AuthService
- JWTUtil
- UserDetailsService
- SecurityConfig
- PasswordEncoder (BCrypt)

Roles:

- ROLE_ADMIN
- ROLE_BUYER
- ROLE_SUPPLIER (Future)
