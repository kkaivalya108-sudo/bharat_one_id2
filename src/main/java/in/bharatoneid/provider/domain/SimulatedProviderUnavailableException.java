package in.bharatoneid.provider.domain;

public class SimulatedProviderUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SimulatedProviderUnavailableException() {
        super("The simulated provider is unavailable");
    }
}
