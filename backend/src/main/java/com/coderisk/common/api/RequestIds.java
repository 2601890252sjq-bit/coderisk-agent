package com.coderisk.common.api;

import java.util.UUID;

final class RequestIds {
    private RequestIds() {
    }

    static String newRequestId() {
        return "req_" + UUID.randomUUID().toString().replace("-", "");
    }
}
