# 💳 Payment App — Spring Boot + MySQL

A **mini payment system** that demonstrates all four OOP pillars inside a production-grade
Spring Boot application with async multithreading.

---

## 🏗️ Architecture Overview

```
┌──────────────────────────────────────────────────────────────────┐
│                        REST Controller                           │
│               POST /api/v1/payments  (HTTP thread)              │
└──────────────────────────┬───────────────────────────────────────┘
                           │  CompletableFuture (non-blocking)
                           ▼
┌──────────────────────────────────────────────────────────────────┐
│              PaymentService  @Async("paymentTaskExecutor")       │
│  ┌─────────────────────────────────────────────────────────┐    │
│  │  1. Lock Account row (PESSIMISTIC_WRITE)                │    │
│  │  2. Account.debit()  ← ENCAPSULATION                   │    │
│  │  3. strategyRegistry.getStrategy(method) ← COMPOSITION │    │
│  │  4. strategy.execute(txn)  ← POLYMORPHISM              │    │
│  └─────────────────────────────────────────────────────────┘    │
└──────────────────────────┬───────────────────────────────────────┘
         ┌─────────────────┼────────────────────┐
         ▼                 ▼                    ▼
   UpiStrategy       CardStrategy        WalletStrategy
   (NPCI rail)     (Visa/MC auth)      (in-app ledger)
                                            ▲
                                    NetBankingStrategy
                                      (NEFT/RTGS)
```

---

## 🎯 OOP Pillars — Where & How

### 1. 🔒 Encapsulation → `Account.java`

```java
// ✅ Private field — no public setter
private BigDecimal balance;

// ✅ All mutations go through validated domain methods
public synchronized void debit(BigDecimal amount) {
    if (this.balance.compareTo(amount) < 0)
        throw new InsufficientFundsException("...");
    this.balance = this.balance.subtract(amount);
}
```
- Balance is **never** set directly from outside.
- The invariant *"balance ≥ 0"* is guaranteed by the entity itself.
- `synchronized` makes the method thread-safe at the object level.

---

### 2. 🗂️ Abstraction → `PaymentStrategy.java`

```java
public interface PaymentStrategy {
    PaymentResult execute(Transaction transaction);
    String getMethodName();
    void validate(BigDecimal amount);
}
```
- `PaymentService` depends only on this interface.
- No concrete class is referenced in the service layer.
- Adding a 5th payment method = write one `@Component` class, zero other changes.

---

### 3. 🔄 Polymorphism → `UpiPaymentStrategy`, `CardPaymentStrategy`, …

| Class | Method-specific behaviour |
|---|---|
| `UpiPaymentStrategy` | NPCI rail, ₹1 min, ₹1,00,000 max, 800ms simulated |
| `CardPaymentStrategy` | Visa/MC auth code, ₹10 min, ₹5,00,000 max, 1200ms |
| `NetBankingPaymentStrategy` | NEFT ref, ₹100 min, 1500ms |
| `WalletPaymentStrategy` | In-app ledger, ₹1 min, ₹20,000 max, 300ms |

All implement the **same interface** → the service calls `strategy.execute(txn)` without an if-else chain.

---

### 4. 🧩 Composition → `PaymentStrategyRegistry.java`

```java
// Spring injects ALL PaymentStrategy beans automatically
public PaymentStrategyRegistry(List<PaymentStrategy> strategies) {
    for (PaymentStrategy s : strategies)
        strategyMap.put(PaymentMethod.valueOf(s.getMethodName()), s);
}

// O(1) lookup — no switch statement
public PaymentStrategy getStrategy(PaymentMethod method) {
    return strategyMap.get(method);
}
```
- `PaymentService` is **composed of** a registry, repositories, and strategies.
- No inheritance hierarchy — just objects wired together.

---

## ⚡ Multithreading

| Feature | Detail |
|---|---|
| Thread pool | `ThreadPoolTaskExecutor` — core 10, max 50, queue 100 |
| Async execution | `@Async("paymentTaskExecutor")` on `processPaymentAsync` |
| Return type | `CompletableFuture<ApiResponse<String>>` — non-blocking HTTP |
| Race condition guard | `@Lock(PESSIMISTIC_WRITE)` on account row + `synchronized` on `debit()` |
| Graceful shutdown | `waitForTasksToCompleteOnShutdown = true`, 30 s timeout |

---

## 🗄️ Database (MySQL)

| Table | Purpose |
|---|---|
| `accounts` | Stores account number, holder name, and **balance** |
| `transactions` | Every payment attempt — PENDING → SUCCESS / FAILED |

Connection pool: **HikariCP** (max 20 connections, matching thread pool).

---

## 🚀 Running the Application

### Prerequisites
- Java 17+
- MySQL 8+
- Maven 3.8+

### Steps

```bash
# 1. Create the database
mysql -u root -p < src/main/resources/schema.sql

# 2. Update credentials in application.properties
spring.datasource.username=root
spring.datasource.password=yourpassword

# 3. Build & run
mvn spring-boot:run
```

---

## 📡 API Reference

### Create Account
```http
POST /api/v1/accounts
Content-Type: application/json

{
  "accountNumber": "ACC001",
  "holderName": "Rahul Sharma",
  "initialBalance": 50000
}
```

### Make a Payment (UPI)
```http
POST /api/v1/payments
Content-Type: application/json

{
  "accountNumber": "ACC001",
  "amount": 1500,
  "paymentMethod": "UPI",
  "description": "Netflix subscription"
}
```

### Make a Payment (Card)
```http
POST /api/v1/payments
Content-Type: application/json

{
  "accountNumber": "ACC001",
  "amount": 5000,
  "paymentMethod": "CARD",
  "description": "Amazon order"
}
```

### Check Transaction Status
```http
GET /api/v1/payments/TXN-A1B2C3D4
```

### Account Balance
```http
GET /api/v1/accounts/ACC001
```

### Transaction History
```http
GET /api/v1/accounts/ACC001/transactions
```

### Stats
```http
GET /api/v1/stats
```

---

## 📂 Project Structure

```
payment-app/
├── pom.xml
└── src/main/java/com/payment/
    ├── PaymentApplication.java          ← @SpringBootApplication + @EnableAsync
    ├── config/
    │   └── AsyncConfig.java             ← ThreadPoolTaskExecutor bean
    ├── controller/
    │   └── PaymentController.java       ← REST API
    ├── dto/
    │   ├── PaymentRequestDto.java
    │   ├── AccountRequestDto.java
    │   ├── ApiResponse.java
    │   └── PaymentResult.java
    ├── entity/
    │   ├── Account.java                 ← ENCAPSULATION (private balance + debit/credit)
    │   └── Transaction.java
    ├── exception/
    │   └── GlobalExceptionHandler.java
    ├── repository/
    │   ├── AccountRepository.java       ← PESSIMISTIC_WRITE lock query
    │   └── TransactionRepository.java
    └── service/
        ├── impl/
        │   └── PaymentService.java      ← @Async + orchestrates OOP pillars
        └── strategy/
            ├── PaymentStrategy.java         ← ABSTRACTION (interface)
            ├── PaymentStrategyRegistry.java ← COMPOSITION (strategy map)
            ├── UpiPaymentStrategy.java      ← POLYMORPHISM impl 1
            ├── CardPaymentStrategy.java     ← POLYMORPHISM impl 2
            ├── NetBankingPaymentStrategy.java
            └── WalletPaymentStrategy.java
```

---

## 🔧 Thread Pool Configuration

```properties
payment.thread.pool.core-size=10      # Always-alive threads
payment.thread.pool.max-size=50       # Burst capacity
payment.thread.pool.queue-capacity=100 # Backlog buffer before rejection
payment.thread.pool.thread-name-prefix=PaymentExecutor-
```

Log output shows the thread name for every payment:
```
12:34:56 [PaymentExecutor-3] INFO  PaymentService - [TXN-A1B2C3D4] Payment initiated
12:34:57 [PaymentExecutor-3] INFO  UpiPaymentStrategy - [UPI] Success. UPI Ref: UPI1713000001
```
