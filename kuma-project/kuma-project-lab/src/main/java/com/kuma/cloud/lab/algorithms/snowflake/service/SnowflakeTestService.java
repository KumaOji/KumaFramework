package com.kuma.cloud.lab.algorithms.snowflake.service;

import com.kuma.cloud.lab.algorithms.snowflake.domain.dto.SnowflakeGenerateDTO;
import com.kuma.cloud.lab.algorithms.snowflake.domain.vo.SnowflakeGenerateVO;
import com.kuma.cloud.lab.algorithms.snowflake.domain.vo.SnowflakeScenarioVO;
import com.kuma.cloud.lab.algorithms.snowflake.support.SnowflakeIdParser.ParsedSnowflakeId;

public interface SnowflakeTestService {

    SnowflakeScenarioVO runScenario();

    SnowflakeGenerateVO generate(SnowflakeGenerateDTO dto);

    ParsedSnowflakeId parse(long id);

}
