# Beginner guide: provider reliability simulation

## Try the page

1. Open the local app and sign in.
2. Choose **Provider demo** in the top navigation.
3. Try **Provider responds**, **Provider unavailable**, and **Provider is slow**.
4. Repeat an unavailable request a few times. After enough failed attempts, the circuit breaker temporarily stops sending requests and returns the safe pending result.

This is only a reliability exercise. The simulator runs inside this application, receives only the account's internal UUID, and saves no verification result. It does not contact an identity or government provider. A simulated `VERIFIED` response is not proof of anyone's identity.

## What the names mean

- **Provider** is another system that a real service might ask to check information. This project uses a simulator instead of a real provider.
- **Adapter** is the small part of an application that translates its own request into the format a provider needs. `SimulatedVerificationProvider` plays that part for this demo.
- **Resilience4j** is a library used to limit how much damage a slow or failing provider can cause. The project uses its built-in policies rather than writing a custom retry or circuit-breaker system.
- **Timeout** is the maximum time the app waits for one provider attempt. Here it is one second. After that, the attempt is treated as failed.
- **Retry** means trying a failed call again. The demo allows up to three attempts and waits longer between them.
- **Exponential backoff** means each retry waits longer than the previous retry. This reduces pressure on a provider that may already be struggling.
- **Circuit breaker** watches recent calls. If enough fail, it temporarily stops making new calls. After a short wait, it lets a small number of calls through to see whether the provider recovered.
- **Fallback** is the safe answer used when the normal call cannot finish. Here the result is `PENDING_VERIFICATION`: the app does not claim that the person was verified or rejected.
- **Port** is an interface describing what the application needs from another system. `VerificationProvider` is the port, so a real adapter could be added later without putting provider-specific code into the rest of the app.
- **Enum** is a Java type whose value must be one of a small named list. The scenario and result status use enums so unsupported labels cannot accidentally become valid states.
- **Interface** is a Java contract listing methods a class must provide. The application uses `VerificationProvider`; the simulator implements it.
- **Exception** is Java's way to represent an operation that failed. The simulated provider throws one when its unavailable scenario is selected.
- **Record** is a compact Java type for carrying data fields. `ProviderResponse` and `DemoVerificationResult` are records; they do not contain database storage behavior.
- **Annotation** is a marker written above Java code that tells a framework to apply behavior. The Resilience4j annotations ask Spring to wrap the provider call with retry, timeout, and circuit-breaker behavior.
- **AOP** means Aspect-Oriented Programming. In this project, Spring AOP lets Resilience4j apply those policies around a method without mixing retry loops into its business code.

## What each new file does

- `src/main/java/in/bharatoneid/provider/domain/DemoProviderScenario.java` — the three scenario names the page can request.
- `src/main/java/in/bharatoneid/provider/domain/DemoVerificationStatus.java` — the only result labels: `SIMULATED_VERIFIED` or `PENDING_VERIFICATION`.
- `src/main/java/in/bharatoneid/provider/domain/SimulatedProviderUnavailableException.java` — a named failure used by the unavailable scenario so Resilience4j knows it may retry.
- `src/main/java/in/bharatoneid/provider/application/VerificationProvider.java` — the port, or contract, between the app's use case and a provider adapter.
- `src/main/java/in/bharatoneid/provider/application/DemoVerificationResult.java` — the result status and beginner-friendly explanation shown on the page.
- `src/main/java/in/bharatoneid/provider/application/ResilientVerificationService.java` — the application service; its annotations apply the configured resilience policies and the pending fallback.
- `src/main/java/in/bharatoneid/provider/infrastructure/SimulatedVerificationProvider.java` — the in-app adapter that succeeds, fails, or waits three seconds depending on the selected scenario. It stores nothing and calls no other service.
- `src/main/java/in/bharatoneid/provider/web/ProviderReliabilityDemoController.java` — handles the signed-in browser page and submits the chosen scenario to the service.
- `src/main/resources/templates/provider-demo.html` — the HTML page with the three scenario buttons and the result message.
- `src/main/resources/application.yaml` — the timeout, retry, delay, and circuit-breaker settings. YAML is a human-readable configuration file.
- `pom.xml` — lists Java libraries the project needs, including Resilience4j and Spring AOP.

The timeout, retry, and circuit-breaker settings are in `src/main/resources/application.yaml`. The service applying those policies is `provider/application/ResilientVerificationService.java`; the simulator is `provider/infrastructure/SimulatedVerificationProvider.java`.

## Before connecting a real provider

Choose the approved provider and its contract, decide exactly which minimum data it may receive, define how credentials are stored and rotated, and review its timeouts, retryable errors, rate limits, privacy terms, and operational support. Do not send real identity documents or identifiers to this simulator.
