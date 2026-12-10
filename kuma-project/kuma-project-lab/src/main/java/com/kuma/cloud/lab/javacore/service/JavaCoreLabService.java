package com.kuma.cloud.lab.javacore.service;

import com.kuma.cloud.lab.javacore.io.domain.dto.FileReadDTO;
import com.kuma.cloud.lab.javacore.io.domain.dto.FileWriteDTO;
import com.kuma.cloud.lab.javacore.domain.dto.HashMapInspectDTO;
import com.kuma.cloud.lab.network.socket.domain.dto.SocketSendDTO;
import com.kuma.cloud.lab.javacore.domain.vo.ClassLoaderDemoVO;
import com.kuma.cloud.lab.javacore.io.domain.vo.FileDemoVO;
import com.kuma.cloud.lab.javacore.io.domain.vo.FileOperationResultVO;
import com.kuma.cloud.lab.javacore.domain.vo.HashMapInspectVO;
import com.kuma.cloud.lab.javacore.domain.vo.JavaCoreScenarioVO;
import com.kuma.cloud.lab.javacore.domain.vo.MarkWordDemoVO;
import com.kuma.cloud.lab.network.socket.domain.vo.SocketDemoVO;

/** 定义控制台可以单独运行或组合展示的 Java 核心机制实验。 */
public interface JavaCoreLabService {

    JavaCoreScenarioVO runScenario();

    ClassLoaderDemoVO demonstrateClassLoading();

    MarkWordDemoVO demonstrateMarkWord();

    HashMapInspectVO inspectHashMap(HashMapInspectDTO dto);

    HashMapInspectVO inspectHashMapCollision();

    SocketDemoVO sendSocketMessage(SocketSendDTO dto);

    FileDemoVO demonstrateFileOperations();

    FileOperationResultVO writeFile(FileWriteDTO dto);

    FileOperationResultVO readFile(FileReadDTO dto);

}
