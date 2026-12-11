package com.kuma.cloud.lab.spring.transaction;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionalEventListenerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 验证提交后独立审计写入，以及两种提交后回调的异常传播。 */
public final class SpringAfterCommitWriteLesson {
    private static final String ORDERS = "SELECT id FROM orders ORDER BY id";
    private static final String AUDITS = "SELECT order_id FROM order_audit ORDER BY order_id";

    private SpringAfterCommitWriteLesson() {}

    enum AuditOutcome { COMMIT, ROLLBACK, FAIL }

    record OrderPlaced(int id, AuditOutcome auditOutcome) {}

    static final class AuditListener {
        private final JdbcTemplate jdbc;
        private final TransactionTemplate auditTransaction;
        private final List<String> listenerCalls = new ArrayList<>();

        AuditListener(JdbcTemplate jdbc, DataSourceTransactionManager manager) {
            this.jdbc = jdbc;
            this.auditTransaction = new TransactionTemplate(manager);
            auditTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        }

        @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
        @Order(1)
        void afterCommit(OrderPlaced event) {
            auditTransaction.executeWithoutResult(status -> {
                var found = jdbc.queryForList("SELECT id FROM orders WHERE id = ?", Integer.class, event.id());
                check("审计使用新事务，并能读到刚提交的订单",
                        status.isNewTransaction() && found.equals(List.of(event.id())), found);
                jdbc.update("INSERT INTO order_audit VALUES (?)", event.id());
                listenerCalls.add("audit:" + event.id());
                if (event.auditOutcome() == AuditOutcome.FAIL) {
                    throw new IllegalStateException("模拟订单审计失败 " + event.id());
                }
                if (event.auditOutcome() == AuditOutcome.ROLLBACK) {
                    status.setRollbackOnly();
                }
            });
        }

        @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
        @Order(2)
        void recordDelivery(OrderPlaced event) {
            listenerCalls.add("delivery:" + event.id());
        }
    }

    public static void main(String[] args) {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try (var context = new AnnotationConfigApplicationContext()) {
            var jdbc = new JdbcTemplate(database);
            var manager = new DataSourceTransactionManager(database);
            context.register(TransactionalEventListenerFactory.class);
            context.registerBean(AuditListener.class, () -> new AuditListener(jdbc, manager));
            context.refresh();

            jdbc.execute("CREATE TABLE orders (id INT PRIMARY KEY)");
            jdbc.execute("CREATE TABLE order_audit (order_id INT PRIMARY KEY REFERENCES orders(id))");
            var orderTransaction = new TransactionTemplate(manager);
            orderTransaction.executeWithoutResult(status -> {
                jdbc.update("INSERT INTO orders VALUES (?)", 1);
                context.publishEvent(new OrderPlaced(1, AuditOutcome.COMMIT));
                var audits = jdbc.queryForList(AUDITS, Integer.class);
                check("订单事务中已发布事件，审计尚未写入", audits.isEmpty(), audits);
            });

            orderTransaction.executeWithoutResult(status -> {
                jdbc.update("INSERT INTO orders VALUES (?)", 2);
                context.publishEvent(new OrderPlaced(2, AuditOutcome.ROLLBACK));
            });

            orderTransaction.executeWithoutResult(status -> {
                jdbc.update("INSERT INTO orders VALUES (?)", 3);
                context.publishEvent(new OrderPlaced(3, AuditOutcome.COMMIT));
                status.setRollbackOnly();
            });

            orderTransaction.executeWithoutResult(status -> {
                jdbc.update("INSERT INTO orders VALUES (?)", 4);
                context.publishEvent(new OrderPlaced(4, AuditOutcome.FAIL));
            });

            var orders = jdbc.queryForList(ORDERS, Integer.class);
            var audits = jdbc.queryForList(AUDITS, Integer.class);
            var calls = context.getBean(AuditListener.class).listenerCalls;
            check("审计失败只回滚审计，订单已提交，后续监听器仍执行且发布事务正常返回",
                    orders.equals(List.of(1, 2, 4)) && audits.equals(List.of(1))
                            && calls.equals(List.of("audit:1", "delivery:1", "audit:2", "delivery:2", "audit:4", "delivery:4")),
                    List.of(orders, audits, calls));

            checkDirectAfterCommitFailure(jdbc, orderTransaction);
        } finally {
            database.shutdown();
        }
    }

    private static void checkDirectAfterCommitFailure(JdbcTemplate jdbc, TransactionTemplate transaction) {
        var callbackFailure = new IllegalStateException("模拟 afterCommit 回调失败");
        try {
            transaction.executeWithoutResult(status -> {
                jdbc.update("INSERT INTO orders VALUES (?)", 5);
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        throw callbackFailure;
                    }
                });
            });
            throw new AssertionError("直接注册的 afterCommit 异常应传给调用方");
        } catch (IllegalStateException caught) {
            var orders = jdbc.queryForList(ORDERS, Integer.class);
            check("直接注册的 afterCommit 回调传播异常，此时订单已经提交",
                    caught == callbackFailure && orders.equals(List.of(1, 2, 4, 5)), orders);
        }
    }
}
