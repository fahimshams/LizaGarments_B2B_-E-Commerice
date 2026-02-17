# System Design

## Actors

- Buyer
- Admin
- Supplier (Future)

## Core Flows

### Product Browsing
User → ProductController → ProductService → DB

### Add to Cart
User → CartController → CartService → DB

### Place Order
User → OrderController → OrderService
- Validate stock
- Deduct inventory
- Save order

### AI Recommendation
User → AIController → AIService → Claude API

## Scalability Plan

Phase 1:
Single application

Phase 2:
Extract AI as microservice

Phase 3:
Event-driven architecture with message broker

## Authentication Flow

### User Registration

Client
→ AuthController
→ AuthService
→ Hash password (BCrypt)
→ Save user
→ Return JWT

### Login

Client
→ AuthController
→ Authenticate credentials
→ Generate JWT
→ Return token

### Protected Request

Client (with JWT)
→ Security Filter
→ Validate token
→ Set Authentication in SecurityContext
→ Controller
