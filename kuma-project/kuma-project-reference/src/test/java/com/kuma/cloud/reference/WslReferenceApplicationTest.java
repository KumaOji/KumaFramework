package com.kuma.cloud.reference;

import org.junit.jupiter.api.Tag;
import org.springframework.test.context.ActiveProfiles;

/** 使用专用 PostgreSQL 测试数据库验证两条数据源路由。 */
@Tag("wsl")
@ActiveProfiles(value = {"wsl", "reference-demo"}, inheritProfiles = false)
class WslReferenceApplicationTest extends ReferenceApplicationTest {}
