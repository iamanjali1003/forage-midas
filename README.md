![Midas](.github/banner.png)

A Spring Boot service that reads transactions from Kafka, validates them, and keeps user balances in a database.

[Task write-ups](https://github.com/iamanjali1003/forage-jpmc-virtual-experience)

## Overview

Built during JPMorgan Chase's Software Engineering job simulation on Forage.
Forage provides the starting project, the tests for each task and the incentive
API. The five tasks, one commit each, are the work in this repository:

| Task | What it added |
| --- | --- |
| 1 | Project dependencies and Kafka configuration |
| 2 | A Kafka consumer for transaction messages |
| 3 | H2 persistence and transaction validation |
| 4 | A call to the incentive API on every valid transaction |
| 5 | A REST endpoint that returns a user's balance |

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Java 17 |
| Framework | Spring Boot 3.5 |
| Messaging | Apache Kafka (embedded broker in tests) |
| Persistence | Spring Data JPA, H2 in-memory database |
| HTTP | Spring Web, `RestTemplate` |
| Build | Maven (wrapper included) |

## How it works

```
  Kafka topic "trader-updates"
        │   { senderId, recipientId, amount }
        v
  TransactionListener          @KafkaListener
        │
        v
  TransactionService           @Transactional
        1. load sender and recipient            ──> H2 (UserRepository)
        2. reject if the amount isn't positive, the sender is paying
           themselves, either user is missing, or the sender can't
           cover the amount
        3. ask for an incentive                 ──> Incentive API, POST :8080/incentive
        4. sender loses the amount; recipient gains the amount plus the incentive
        5. save both users and a TransactionRecord

  GET /balance?userId=1  ──>  BalanceController  ──>  H2
```

The whole update runs in one transaction, so a failure part-way leaves no
balance half-changed. If the incentive API can't be reached, the transfer still
goes through with an incentive of zero.

| Method | Path | Returns |
| --- | --- | --- |
| `GET` | `/balance?userId=<id>` | `{ "amount": <balance> }`, or `0` for an unknown user |

## Getting started

Needs JDK 17. The Maven wrapper downloads everything else.

```bash
./mvnw test -Dtest='!Task*Tests'     # the unit tests; no Kafka or incentive API needed
./mvnw test -Dtest=TaskOneTests      # one Forage task verifier
```

The `Task*Tests` classes are Forage's task verifiers, not an automated test
suite. Each one prints an answer to submit or waits for you to inspect the app
in a debugger, and three of them loop forever until stopped. Run them one at a
time with `-Dtest=TaskXTests`. A plain `./mvnw test` starts all of them and
never finishes.

| Verifier | Needs | Ends on its own | What to do |
| --- | --- | --- | --- |
| `TaskOneTests` | nothing | yes | submit the printed output block |
| `TaskTwoTests` | port 9092 free (it starts an embedded Kafka broker) | no | watch transactions arrive at a breakpoint in `TransactionListener`, then stop it |
| `TaskThreeTests` | port 9092 free | no | read waldorf's balance in the debugger, then stop it |
| `TaskFourTests` | port 9092 free, incentive API running on port 8080 | no | read wilbur's balance in the debugger, then stop it |
| `TaskFiveTests` | ports 9092 and 33400 free, incentive API running on port 8080 | yes | submit the 13 balances it prints |

Start the incentive API with `java -jar services/transaction-incentive-api.jar`
in another terminal. Task 3 came before incentives, so leave the API stopped
for it; with the API running, every balance also includes incentives. Stop a
looping verifier with Ctrl+C.

To run the service on its own, start a Kafka broker on `localhost:9092` and the
incentive API, then the app:

```bash
java -jar services/transaction-incentive-api.jar   # port 8080
./mvnw spring-boot:run                             # port 33400
```

The incentive API address is `midas.incentive.url` in `application.yml`
(default `http://localhost:8080/incentive`). To point at another one, set the
`MIDAS_INCENTIVE_URL` environment variable.

## Project structure

```
src/main/java/com/jpmc/midascore/
├── component/
│   ├── TransactionListener.java    Kafka consumer
│   └── DatabaseConduit.java
├── config/                         Kafka and RestTemplate setup
├── controller/
│   └── BalanceController.java      GET /balance
├── entity/                         UserRecord, TransactionRecord (JPA)
├── foundation/                     Transaction, Incentive, Balance
├── repository/                     Spring Data repositories
└── service/
    ├── TransactionService.java     validation and balance updates
    └── IncentiveService.java       calls the incentive API
```

## Credits

The starting project, task tests and incentive API come from JPMorgan Chase's
Software Engineering job simulation on [Forage](https://www.theforage.com/).
Tasks built by [Anjali](https://iamanjali1003.github.io).
