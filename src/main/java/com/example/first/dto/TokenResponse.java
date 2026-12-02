package com.example.first.dto;

import java.time.Instant;

public record TokenResponse(String accessToken, Instant expiresAt) {}
