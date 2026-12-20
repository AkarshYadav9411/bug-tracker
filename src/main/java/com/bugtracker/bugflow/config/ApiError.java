package com.bugtracker.bugflow.config;

import java.time.Instant;

public record ApiError(Instant timestamp, int status, String error, String message, String path) {
}
