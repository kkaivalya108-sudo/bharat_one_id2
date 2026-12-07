package in.bharatoneid.provider.infrastructure;

import in.bharatoneid.provider.application.VerificationProvider;
import in.bharatoneid.provider.domain.DemoProviderScenario;
import in.bharatoneid.provider.domain.SimulatedProviderUnavailableException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

/** Local stand-in. It receives only an opaque account UUID and stores nothing. */
@Component
public class SimulatedVerificationProvider implements VerificationProvider {

    @Override
    public CompletionStage<ProviderResponse> verify(UUID internalAccountReference, DemoProviderScenario scenario) {
        return switch (scenario) {
            case RESPONDS -> CompletableFuture.completedFuture(new ProviderResponse(true));
            case UNAVAILABLE -> CompletableFuture.failedFuture(new SimulatedProviderUnavailableException());
            case SLOW -> CompletableFuture.supplyAsync(() -> {
                try {
                    TimeUnit.SECONDS.sleep(3);
                    return new ProviderResponse(true);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new CompletionException(exception);
                }
            });
        };
    }
}
