package com.lxj.brandcollateral.order.dto;

import java.time.LocalDateTime;

public record OrderTraceView(LocalDateTime traceTime, String content) {
}
