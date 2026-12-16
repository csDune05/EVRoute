package com.evroute.assistant.common.error;

public interface ErrorCode {

    String code();

    int httpStatus();

    String problemType();

    String title();

    String defaultMessage();
}
