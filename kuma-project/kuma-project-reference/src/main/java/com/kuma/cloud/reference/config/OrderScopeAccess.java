package com.kuma.cloud.reference.config;

import com.kuma.boot.common.enums.ResultEnum;
import com.kuma.boot.common.exception.BusinessException;
import com.kuma.cloud.reference.domain.enums.DataScope;
import org.springframework.core.env.Environment;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class OrderScopeAccess {
    private final boolean demo;

    public OrderScopeAccess(Environment environment) {
        this.demo = environment.matchesProfiles(SecurityConfig.DEMO_PROFILE);
    }

    public void requireScope(DataScope scope) {
        if (demo) return;

        String required = switch (scope) {
            case MAIN -> "reference:scope:main";
            case SANDBOX -> "reference:scope:sandbox";
        };
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream().noneMatch(authority -> required.equals(authority.getAuthority()))) {
            throw new BusinessException(ResultEnum.FORBIDDEN);
        }
    }
}
