package houduan;

import com.campus.registration.dto.RegistrationMessage;
import com.campus.registration.entity.Registration;
import com.campus.registration.mapper.RegistrationMapper;
import com.campus.registration.service.ActivityServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RegistrationConsumer {

    private final RegistrationMapper registrationMapper;
    private final ActivityServiceClient activityServiceClient;

    private static final int BATCH_SIZE = 100;
    private List<Registration> batchList = new ArrayList<>();

    @KafkaListener(topics = "${kafka.topic.registration}",
            groupId = "${spring.kafka.consumer.group-id}",
            concurrency = "3")
    public void processRegistration(ConsumerRecord<String, RegistrationMessage> record,
                                    Acknowledgment ack) {
        try {
            RegistrationMessage message = record.value();
            log.info("处理报名消息: 活动ID={}, 用户ID={}",
                    message.getActivityId(), message.getUserId());

            // 创建报名记录
            Registration registration = new Registration();
            registration.setActivityId(message.getActivityId());
            registration.setUserId(message.getUserId());
            registration.setStatus(Registration.Status.PENDING.getCode());
            registration.setSubmitTime(LocalDateTime.now());
            registration.setSource(message.getSource());

            // 添加到批量列表
            batchList.add(registration);

            // 达到批量大小，执行批量插入
            if (batchList.size() >= BATCH_SIZE) {
                processBatch();
            }

            // 手动提交offset
            ack.acknowledge();

        } catch (Exception e) {
            log.error("处理报名消息失败: {}", e.getMessage(), e);
            // 发送到死信队列
            sendToDlq(record);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void processBatch() {
        if (batchList.isEmpty()) {
            return;
        }

        try {
            log.info("开始批量处理报名记录，数量: {}", batchList.size());

            // 批量插入报名记录
            for (Registration registration : batchList) {
                registrationMapper.insert(registration);

                // 更新活动报名人数
                activityServiceClient.incrementRegisteredCount(registration.getActivityId());

                // 发送报名成功通知
                sendNotification(registration.getUserId(), "报名成功");
            }

            log.info("批量处理完成，处理数量: {}", batchList.size());

            // 清空批量列表
            batchList.clear();

        } catch (Exception e) {
            log.error("批量处理失败: {}", e.getMessage(), e);
            throw e;
        }
    }

    // 定时处理剩余数据
    @Scheduled(fixedDelay = 5000)
    public void processRemaining() {
        if (!batchList.isEmpty()) {
            processBatch();
        }
    }

    private void sendToDlq(ConsumerRecord<String, RegistrationMessage> record) {
        // 实现死信队列逻辑
        log.warn("发送到死信队列: {}", record.value());
    }

    private void sendNotification(Long userId, String message) {
        // 实现通知逻辑
        log.info("发送通知给用户{}: {}", userId, message);
    }
}