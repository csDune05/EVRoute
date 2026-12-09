package com.evroute.charging.common.error;

public interface ErrorCode {

    String code();

    int httpStatus();

    String title();

    String problemType();

    String defaultMessage();
}
