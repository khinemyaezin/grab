package com.grab.framework.exception;

public class DownstreamServiceException extends DomainException {

    private final String serviceName;

    public DownstreamServiceException(String serviceName, Throwable cause) {
        super(
                new DownstreamServiceError.Unavailable(serviceName),
                "Downstream service unavailable: " + serviceName,
                cause
        );
        this.serviceName = serviceName;
    }

    public DownstreamServiceException(String serviceName, String message) {
        super(
                new DownstreamServiceError.Unavailable(serviceName),
                message
        );
        this.serviceName = serviceName;
    }

    public String getServiceName() {
        return serviceName;
    }
}
