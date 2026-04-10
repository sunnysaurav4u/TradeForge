# 🚀 Trading Platform (Spring Boot)

A backend trading platform inspired by apps like Zerodha Kite.  
This project provides a **production-ready foundation** for building a scalable trading system with users, orders, wallets, market data, alerts, and notifications.

> ⚠️ This is a **simulated trading system** — no real broker/exchange integration yet.

---

## 🧱 Tech Stack

- Java 17  
- Spring Boot 3  
- Spring Security (JWT)  
- Spring Data JPA  
- PostgreSQL  
- Redis  
- Docker & Docker Compose  
- Maven  

---

## ✨ Features

### 👤 User Management
- Create and manage users
- Role-based access:
  - `ADMIN`
  - `TRADER`

### 📈 Market & Instruments
- Create instruments (stocks, crypto, forex, ETFs)
- Update and fetch live prices

### 💰 Wallet System
- Deposit funds
- Ledger tracking (audit-friendly)
- Buy/sell cash flow management

### 📊 Orders (Simulated)
- Place `MARKET` and `LIMIT` orders
- Instant execution (for now)
- Wallet debit/credit handling

### 📦 Portfolio
- Holdings tracking
- Position updates after trades

### 🔔 Alerts & Notifications
- Price alerts
- Event-driven notification system
- Stored notifications (future: email/push)

### 🔐 Security
- JWT-based authentication
- Role-based authorization

---

## 🧠 Architecture Overview

Modular monolith designed for **future microservices extraction**:

| Module | Responsibility |
|------|--------|
| user-account-service | Users & identity |
| instrument-service | Tradable assets |
| market-data-service | Prices & ticks |
| order-service | Order lifecycle |
| portfolio-service | Holdings & P&L |
| alert-service | Price alerts |
| notification-service | Notifications |

---

## 🔄 Event Flow

1. Price updated → `/api/market-data/prices`  
2. Event published → `MarketPriceUpdatedEvent`  
3. Alert service listens  
4. Matching alerts trigger  
5. Notification created  

👉 Future-ready for:
- Kafka  
- RabbitMQ  
- Redis Streams  

---

## 🔑 Authentication

JWT-based login:

```bash
POST /api/auth/login


