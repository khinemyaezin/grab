package com.grab.framework.exception;

import java.util.Map;

public class RemoteDomainException extends DomainException {

    public RemoteDomainException(ErrorCategory kind, String code, Map<String, Object> args, String defaultMessage) {
        super(new RemoteErrorSource(kind, code, args), defaultMessage);
    }

    public RemoteDomainException(MessageSource messageSource, String defaultMessage) {
        super(new RemoteErrorSource(messageSource.kind(), messageSource.code(), messageSource.args()), defaultMessage);
    }
}
