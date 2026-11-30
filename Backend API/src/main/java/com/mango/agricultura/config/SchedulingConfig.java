package com.mango.agricultura.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Habilita los jobs de expiración y el relay del outbox.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
