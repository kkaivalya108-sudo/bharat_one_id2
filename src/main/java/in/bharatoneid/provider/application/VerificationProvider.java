package in.bharatoneid.provider.application;

import in.bharatoneid.provider.domain.DemoProviderScenario;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

/** Port that the application would use to call an approved verification provider. */
public interface VerificationProvider {

    CompletionStage<ProviderResponse> verify(UUID internalAccountReference, DemoProviderScenario scenario);

    record ProviderResponse(boolean verified) {
    }
}
