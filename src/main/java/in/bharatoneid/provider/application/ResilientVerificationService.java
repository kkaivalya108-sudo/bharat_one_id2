package in.bharatoneid.provider.application;

import in.bharatoneid.provider.domain.DemoProviderScenario;
import in.bharatoneid.provider.domain.DemoVerificationStatus;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.springframework.stereotype.Service;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;

/** Applies the configured Resilience4j policies to the provider boundary. */
@Service
public class ResilientVerificationService {

    private final VerificationProvider provider;

    public ResilientVerificationService(VerificationProvider provider) {
        this.provider = provider;
    }

    @CircuitBreaker(name = "demoVerification")
    @Retry(name = "demoVerification", fallbackMethod = "keepPending")
    @TimeLimiter(name = "demoVerification")
    public CompletionStage<DemoVerificationResult> verify(UUID internalAccountReference,
            DemoProviderScenario scenario) {
        return provider.verify(internalAccountReference, scenario).thenApply(response -> response.verified()
                ? new DemoVerificationResult(DemoVerificationStatus.SIMULATED_VERIFIED,
                        "The simulated provider responded. This is not a real identity check.")
                : pendingResult());
    }

    private CompletionStage<DemoVerificationResult> keepPending(UUID internalAccountReference,
            DemoProviderScenario scenario, Throwable failure) {
        return CompletableFuture.completedFuture(pendingResult());
    }

    private DemoVerificationResult pendingResult() {
        return new DemoVerificationResult(DemoVerificationStatus.PENDING_VERIFICATION,
                "The provider did not respond in time or is unavailable. No verification decision was made.");
    }
}
