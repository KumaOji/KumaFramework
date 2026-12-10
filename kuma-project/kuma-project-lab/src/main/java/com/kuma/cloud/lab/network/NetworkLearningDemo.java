package com.kuma.cloud.lab.network;

import com.kuma.cloud.lab.network.http.webhook.WebhookLesson;
import com.kuma.cloud.lab.network.socket.SocketLesson;
import com.kuma.cloud.lab.network.socket.SocketLifecycleLesson;

/** Local-only network lessons; ephemeral ports, JDK 25, no Spring or external services. */
public final class NetworkLearningDemo {
    private NetworkLearningDemo() { }

    public static void main(String[] args) throws Exception {
        WebhookLesson.run();
        SocketLesson.run();
        System.out.println(SocketLifecycleLesson.run());
        System.out.println("全部 Webhook 与 Socket 实验通过。");
    }

    public static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
