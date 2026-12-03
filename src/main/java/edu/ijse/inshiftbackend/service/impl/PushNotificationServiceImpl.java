package edu.ijse.inshiftbackend.service.impl;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import edu.ijse.inshiftbackend.repository.EmployeeDeviceFCMTokenRepository;
import edu.ijse.inshiftbackend.service.PushNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class PushNotificationServiceImpl implements PushNotificationService {

    private final EmployeeDeviceFCMTokenRepository employeeDeviceTokenRepository;

    @Override
    public void sendToToken(
            String token,
            String title,
            String body,
            Map<String, String> data
    ) {
        try {
            Message.Builder builder = Message.builder()
                    .setToken(token);

            Map<String, String> payload = new HashMap<>();

            if (data != null && !data.isEmpty()) {
                payload.putAll(data);
            }

            payload.put("title", title != null && !title.isBlank() ? title : "InShift");
            payload.put("body", body != null && !body.isBlank() ? body : "You have a new notification.");

            builder.putAllData(payload);

            String id = FirebaseMessaging.getInstance().send(builder.build());
            log.info("FCM message sent successfully. messageId={}", id);
        } catch (FirebaseMessagingException e) {
            deactivatePermanentlyInvalidToken(token, e);
            log.error("Failed to send push notification", e);
            throw new RuntimeException("Failed to send push notification", e);
        } catch (Exception e) {
            log.error("Failed to send push notification", e);
            throw new RuntimeException("Failed to send push notification", e);
        }
    }

    private void deactivatePermanentlyInvalidToken(String token, FirebaseMessagingException e) {
        MessagingErrorCode code = e.getMessagingErrorCode();

        if (code != MessagingErrorCode.UNREGISTERED
                && code != MessagingErrorCode.SENDER_ID_MISMATCH) {
            return;
        }

        try {
            employeeDeviceTokenRepository.findByFcmToken(token).ifPresent(tokenEntity -> {
                tokenEntity.setActive(false);
                tokenEntity.setLastUsedAt(LocalDateTime.now());
                employeeDeviceTokenRepository.save(tokenEntity);

                log.warn(
                        "Deactivated permanently invalid FCM token id={} reason={}",
                        tokenEntity.getId(),
                        code
                );
            });
        } catch (Exception cleanupError) {
            log.warn("Could not deactivate invalid FCM token: {}", cleanupError.getMessage());
        }
    }
}


//package edu.ijse.inshiftbackend.service.impl;
//
//import com.google.firebase.messaging.FirebaseMessaging;
//import com.google.firebase.messaging.Message;
//import edu.ijse.inshiftbackend.service.PushNotificationService;
//import org.springframework.stereotype.Service;
//
//import java.util.HashMap;
//import java.util.Map;
//
//@Service
//public class PushNotificationServiceImpl implements PushNotificationService {
//
//    @Override
//    public void sendToToken(
//            String token,
//            String title,
//            String body,
//            Map<String, String> data
//    ) {
//        try {
//            Message.Builder builder = Message.builder()
//                    .setToken(token);
//
//            Map<String, String> payload = new HashMap<>();
//
//            if (data != null && !data.isEmpty()) {
//                payload.putAll(data);
//            }
//
//            payload.put("title", title != null && !title.isBlank() ? title : "InShift");
//            payload.put("body", body != null && !body.isBlank() ? body : "You have a new notification.");
//
//            builder.putAllData(payload);
//
//            String id = FirebaseMessaging.getInstance().send(builder.build());
//            System.out.println("FCM message sent id=" + id);
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to send push notification", e);
//        }
//    }
//}