package com.evroute.routing.common.error;

public interface ErrorCode {

    String code();

    int httpStatus();

    String title();

    String problemType();

    String defaultMessage();
}
