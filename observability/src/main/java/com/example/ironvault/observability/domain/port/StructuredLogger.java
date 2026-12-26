package com.example.ironvault.observability.domain.port;

import java.util.Map;

public interface StructuredLogger {

  void info(String eventName, Map<String, Object> fields);

  void warn(String eventName, Map<String, Object> fields);

  void error(String eventName, Map<String, Object> fields, Throwable throwable);
}

