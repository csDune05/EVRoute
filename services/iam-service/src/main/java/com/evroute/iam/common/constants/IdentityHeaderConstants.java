package com.evroute.iam.common.constants;

public final class IdentityHeaderConstants {

    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";
    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String USER_EMAIL_HEADER = "X-User-Email";
    public static final String USER_ROLE_HEADER = "X-User-Role";

    public static final String ATTR_USER_ID = "evroute.auth.userId";
    public static final String ATTR_USER_EMAIL = "evroute.auth.email";
    public static final String ATTR_USER_ROLE = "evroute.auth.role";

    private IdentityHeaderConstants() {
    }
}
