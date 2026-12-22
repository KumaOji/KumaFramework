package com.kuma.cloud.reference.controller;

import com.kuma.boot.auditlog.annotation.AuditLog;
import com.kuma.boot.auditlog.enums.OperateType;
import com.kuma.boot.security.spring.access.expression.Authorize;
import com.kuma.cloud.reference.config.OrderPermissions;
import com.kuma.cloud.reference.config.OrderScopeAccess;
import com.kuma.cloud.reference.domain.dto.CreateOrderDTO;
import com.kuma.cloud.reference.domain.enums.DataScope;
import com.kuma.cloud.reference.domain.qo.OrderPageQO;
import com.kuma.cloud.reference.domain.vo.OrderVO;
import com.kuma.boot.common.model.result.PageResultRecord;
import com.kuma.boot.web.annotation.BusinessApi;
import com.kuma.cloud.reference.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import java.net.URI;
import java.util.concurrent.CompletableFuture;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "订单")
@BusinessApi
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;
    private final AsyncTaskExecutor executor;
    private final OrderScopeAccess scopeAccess;

    public OrderController(OrderService orderService, OrderScopeAccess scopeAccess,
            @Qualifier("asyncThreadPoolTaskExecutor") AsyncTaskExecutor executor) {
        this.orderService = orderService;
        this.executor = executor;
        this.scopeAccess = scopeAccess;
    }

    @PostMapping
    @Authorize(OrderPermissions.WRITE)
    @Operation(summary = "创建订单")
    @AuditLog(module = "reference.orders", type = OperateType.CREATE,
            description = "'创建订单 scope=' + #scope", recordParams = false)
    public ResponseEntity<OrderVO> create(@Valid @RequestBody CreateOrderDTO request,
            @RequestParam(defaultValue = "MAIN") DataScope scope) {
        scopeAccess.requireScope(scope);
        var order = orderService.create(request, scope);
        return ResponseEntity.created(URI.create("/api/orders/" + order.id() + "?scope=" + scope)).body(order);
    }

    @GetMapping("/{id}")
    @Authorize(OrderPermissions.READ)
    @Operation(summary = "查询订单详情")
    public CompletableFuture<OrderVO> get(@PathVariable Long id, @RequestParam(defaultValue = "MAIN") DataScope scope) {
        scopeAccess.requireScope(scope);
        return executor.submitCompletable(() -> orderService.get(id, scope));
    }

    @GetMapping
    @Authorize(OrderPermissions.READ)
    @Operation(summary = "分页查询订单")
    public CompletableFuture<PageResultRecord<OrderVO>> page(@Valid @ParameterObject @ModelAttribute OrderPageQO query) {
        scopeAccess.requireScope(query.getScope());
        return executor.submitCompletable(() -> orderService.page(query));
    }

    @PostMapping("/{id}/confirm")
    @Authorize(OrderPermissions.WRITE)
    @Operation(summary = "确认订单")
    @AuditLog(module = "reference.orders", type = OperateType.UPDATE,
            description = "'确认订单 CREATED -> CONFIRMED scope=' + #scope", bizId = "#scope + ':' + #id",
            recordParams = false)
    public OrderVO confirm(@PathVariable Long id, @RequestParam(defaultValue = "MAIN") DataScope scope) {
        scopeAccess.requireScope(scope);
        return orderService.confirm(id, scope);
    }
}
