package com.melodia.account;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Security helper beans owned by the account module. Session tracking lives in {@code common/config/SecurityConfig}
 * so all web slices share a single {@code SessionRegistry} bean without duplicate definitions.
 */
@Configuration
public class AccountSecurityBeans {

    @Bean
    @ConditionalOnMissingBean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
