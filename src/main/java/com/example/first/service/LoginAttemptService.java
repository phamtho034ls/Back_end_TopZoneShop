package com.example.first.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

// shortcut: in-memory, single instance only; move to Redis/DB before scaling out
@Service
public class LoginAttemptService {
  static final int MAX_FAILURES = 5;
  static final Duration WINDOW = Duration.ofMinutes(15);
  static final Duration LOCK = Duration.ofMinutes(15);
  private static final int MAX_TRACKED = 10_000;

  private record State(int failures, Instant windowStart, Instant lockedUntil) {
    boolean stale(Instant now) {
      return now.isAfter(windowStart.plus(WINDOW)) && (lockedUntil == null || now.isAfter(lockedUntil));
    }
  }

  private final Map<String, State> states = new ConcurrentHashMap<>();

  public void check(String email) {
    State s = states.get(key(email));
    if (s != null && s.lockedUntil() != null && Instant.now().isBefore(s.lockedUntil())) {
      throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
          "Đăng nhập sai quá nhiều lần, vui lòng thử lại sau 15 phút");
    }
  }

  public void failed(String email) {
    Instant now = Instant.now();
    // Bound memory when someone sprays random emails.
    if (states.size() > MAX_TRACKED) states.values().removeIf(s -> s.stale(now));
    states.compute(key(email), (k, s) -> {
      if (s == null || s.stale(now)) return new State(1, now, null);
      int n = s.failures() + 1;
      return new State(n, s.windowStart(), n >= MAX_FAILURES ? now.plus(LOCK) : null);
    });
  }

  public void succeeded(String email) {
    states.remove(key(email));
  }

  // Emails match case-insensitively in the DB, so the lock must too.
  private static String key(String email) {
    return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
  }
}
