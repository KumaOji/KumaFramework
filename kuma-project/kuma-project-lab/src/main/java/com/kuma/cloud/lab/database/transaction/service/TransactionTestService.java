package com.kuma.cloud.lab.database.transaction.service;

import com.kuma.cloud.lab.database.transaction.domain.dto.TransactionTransferDTO;
import com.kuma.cloud.lab.database.transaction.domain.vo.TransactionTransferVO;

public interface TransactionTestService {

    TransactionTransferVO transfer(TransactionTransferDTO dto);
}
