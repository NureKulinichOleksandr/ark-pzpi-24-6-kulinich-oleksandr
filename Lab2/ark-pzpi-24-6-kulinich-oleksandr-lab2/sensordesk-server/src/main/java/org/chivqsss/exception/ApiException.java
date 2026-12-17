package org.chivqsss.exception;

/**
 * Виняток прикладного рівня з кодом помилки та ключем локалізованого повідомлення.
 */
public class ApiException extends RuntimeException {

    private final ErrorCode errorCode;
    private final String messageKey;
    private final transient Object[] args;

    public ApiException(ErrorCode errorCode, String messageKey, Object... args) {
        super(messageKey);
        this.errorCode = errorCode;
        this.messageKey = messageKey;
        this.args = args;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public Object[] getArgs() {
        return args;
    }
}
