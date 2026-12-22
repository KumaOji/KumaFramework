package com.kuma.cloud.reference.config;

import com.kuma.boot.common.enums.ResultEnum;
import com.kuma.boot.common.exception.BusinessException;
import com.kuma.cloud.reference.domain.enums.DataScope;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class OrderScopeAccess {
    public void requireScope(DataScope scope) {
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
