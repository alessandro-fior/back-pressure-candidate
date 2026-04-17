# Back Pressure Candidate

A Java-based project demonstrating back-pressure handling and system resilience under load, built with Gradle and infrastructure managed via Pulumi.

---

## 🚀 Overview

This project explores techniques for managing back-pressure in distributed systems, ensuring stability and responsiveness when handling high-throughput workloads.

Key goals:

* Prevent system overload
* Maintain throughput under pressure
* Demonstrate scalable design patterns

---

## 🛠️ Tech Stack

* **Java**
* **Gradle**
* **Pulumi** (infrastructure as code)
* (Optional: add frameworks if used, e.g. Spring Boot, Reactor, etc.)

---

## 📦 Project Structure

```
.
├── src/                # Application source code
├── build.gradle        # Gradle build configuration
├── settings.gradle
├── gradlew             # Gradle wrapper
├── gradle/             # Wrapper files
└── pulumi/             # Infrastructure definitions (if applicable)
```

---

## ⚙️ Getting Started

### Prerequisites

* Java 17+ (or your version)
* Git

---

### Run locally

```bash
./gradlew build
./gradlew run
```

---

### Run tests

```bash
./gradlew test
```

---

## 🧠 Back-Pressure Strategy

This project demonstrates:

* Controlled request handling
* Queueing and throttling
* Load shedding (if applicable)
* Reactive or asynchronous processing (if applicable)

> Update this section with the exact approach you implemented.

---

## ☁️ Infrastructure (Pulumi)

If using Pulumi:

```bash
cd pulumi
pulumi up
```

---

## 📌 Notes

* Build artifacts and local environments are excluded via `.gitignore`
* Designed to be lightweight and reproducible

---

## 👤 Author

Alessandro Fior

---

## 📄 License

MIT (or specify your choice)
