package in.bharatoneid.provider.application;

import in.bharatoneid.provider.domain.DemoVerificationStatus;

public record DemoVerificationResult(DemoVerificationStatus status, String explanation) {
}
