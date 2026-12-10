package com.kuma.cloud.lab.algorithms.bloom.service;

import com.kuma.cloud.lab.algorithms.bloom.domain.dto.BloomContainsDTO;
import com.kuma.cloud.lab.algorithms.bloom.domain.vo.BloomContainsVO;
import com.kuma.cloud.lab.algorithms.bloom.domain.vo.BloomScenarioVO;

public interface BloomTestService {

    BloomScenarioVO runScenario();

    BloomContainsVO add(String value);

    BloomContainsVO contains(BloomContainsDTO dto);

}
