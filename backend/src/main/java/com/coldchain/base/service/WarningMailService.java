package com.coldchain.base.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.coldchain.base.entity.Device;
import com.coldchain.base.entity.WarningRecord;
import com.coldchain.base.mapper.DeviceMapper;
import com.coldchain.base.mapper.WarningRecordMapper;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

/**
 * 超温邮件提醒服务：持续超温达阈值（默认 5 分钟）且未提醒过的预警，发送告警邮件并标记。
 * 幂等：email_sent=1 后不再重复发送；发送失败不标记，由定时任务下轮重试。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WarningMailService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final JavaMailSender mailSender;
    private final WarningRecordMapper warningRecordMapper;
    private final DeviceMapper deviceMapper;

    @Value("${spring.mail.username:}")
    private String mailFrom;

    @Value("${app.mail.warning-to:}")
    private String warningTo;

    @Value("${app.mail.warning-threshold-sec:300}")
    private int thresholdSec;

    @Value("${app.mail.max-send-per-round:50}")
    private int maxSendPerRound;

    /** 扫描并发送超温邮件，单轮有上限保护 */
    public void sendPending() {
        List<String> toList = parseReceivers(warningTo);
        if (toList.isEmpty()) {
            log.warn("[邮件提醒] 未配置收件人 app.mail.warning-to，跳过");
            return;
        }
        List<WarningRecord> pending = warningRecordMapper.selectList(
                new LambdaQueryWrapper<WarningRecord>()
                        .eq(WarningRecord::getStatus, 0)
                        .ge(WarningRecord::getDurationSec, thresholdSec)
                        // 只提醒最近 24 小时内开始、仍未处置的超温：避免历史存量数据一次性轰炸
                        .ge(WarningRecord::getStartTime, LocalDateTime.now().minusHours(24))
                        .and(w -> w.isNull(WarningRecord::getEmailSent).or().eq(WarningRecord::getEmailSent, 0))
                        .orderByAsc(WarningRecord::getStartTime)
                        .last("LIMIT " + maxSendPerRound));
        if (pending.isEmpty()) {
            return;
        }
        log.info("[邮件提醒] 本轮待发送超温告警 {} 条（阈值 {}s）", pending.size(), thresholdSec);
        int ok = 0;
        for (WarningRecord record : pending) {
            try {
                sendWarningMail(record, toList);
                WarningRecord mark = new WarningRecord();
                mark.setId(record.getId());
                mark.setEmailSent(1);
                mark.setEmailSentTime(LocalDateTime.now());
                warningRecordMapper.updateById(mark);
                ok++;
            } catch (Exception e) {
                log.error("[邮件提醒] 预警 {} 邮件发送失败：{}", record.getId(), e.getMessage());
            }
        }
        log.info("[邮件提醒] 本轮成功发送 {} 封", ok);
    }

    private void sendWarningMail(WarningRecord record, List<String> toList) throws Exception {
        Device device = deviceMapper.selectById(record.getDeviceId());
        String deviceName = device != null && StringUtils.hasText(device.getDeviceName()) ? device.getDeviceName() : record.getDeviceCode();
        String deviceCode = record.getDeviceCode();
        String location = device != null && StringUtils.hasText(device.getLocation()) ? device.getLocation() : "—";
        String vehicleNo = device != null && StringUtils.hasText(device.getVehicleNo()) ? device.getVehicleNo() : "—";
        String range = device != null && device.getMinTemp() != null && device.getMaxTemp() != null
                ? String.format("%.1f ~ %.1f ℃", device.getMinTemp(), device.getMaxTemp())
                : "—";
        String levelCn = switch (record.getLevel() == null ? "" : record.getLevel()) {
            case "CRITICAL" -> "严重";
            case "WARNING" -> "一般";
            default -> "高";
        };
        String start = record.getStartTime() != null ? record.getStartTime().format(FMT) : "—";
        long minutes = (record.getDurationSec() == null ? 0 : record.getDurationSec()) / 60;

        String subject = String.format("[冷链超温告警-%s] %s 已持续超温 %d 分钟", levelCn, deviceName, minutes);
        String html = """
                <div style="font-family:'Microsoft YaHei',Arial,sans-serif;max-width:640px;margin:0 auto;padding:24px;background:#f7fafc;border-radius:12px">
                  <div style="background:linear-gradient(135deg,#5cc8b0,#7fd4c2);border-radius:10px;padding:18px 24px;color:#fff">
                    <div style="font-size:20px;font-weight:600">❄ 冷链温控超温告警</div>
                    <div style="font-size:13px;opacity:.9;margin-top:4px">多品类冷链运输系统 · 请尽快处置</div>
                  </div>
                  <table style="width:100%%;border-collapse:collapse;margin-top:16px;background:#fff;border-radius:10px;overflow:hidden;font-size:14px">
                    <tr><td style="padding:10px 16px;color:#8aa0ad;width:110px">设备名称</td><td style="padding:10px 16px;font-weight:600">%s（%s）</td></tr>
                    <tr style="background:#f2f8f6"><td style="padding:10px 16px;color:#8aa0ad">当前位置</td><td style="padding:10px 16px">%s</td></tr>
                    <tr><td style="padding:10px 16px;color:#8aa0ad">绑定车辆</td><td style="padding:10px 16px">%s</td></tr>
                    <tr style="background:#f2f8f6"><td style="padding:10px 16px;color:#8aa0ad">实时温度</td><td style="padding:10px 16px;color:#e06c75;font-size:22px;font-weight:700">%.1f ℃</td></tr>
                    <tr><td style="padding:10px 16px;color:#8aa0ad">合规温区</td><td style="padding:10px 16px">%s</td></tr>
                    <tr style="background:#f2f8f6"><td style="padding:10px 16px;color:#8aa0ad">超温开始</td><td style="padding:10px 16px">%s</td></tr>
                    <tr><td style="padding:10px 16px;color:#8aa0ad">持续时长</td><td style="padding:10px 16px;font-weight:600">%d 分钟（≥ 5 分钟触发提醒）</td></tr>
                    <tr style="background:#f2f8f6"><td style="padding:10px 16px;color:#8aa0ad">预警级别</td><td style="padding:10px 16px;font-weight:600">%s</td></tr>
                  </table>
                  <div style="margin-top:16px;padding:12px 16px;background:#fff4e6;border-radius:8px;font-size:13px;color:#b26a00">
                    此邮件由系统自动发送，请登录系统「物流温控 → 超温预警」查看并处置；如误报请标记为误报，避免影响后续告警。
                  </div>
                </div>
                """.formatted(deviceName, deviceCode, location, vehicleNo,
                record.getTempValue() == null ? 0 : record.getTempValue(), range, start, minutes, levelCn);

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(mailFrom);
        helper.setTo(toList.toArray(new String[0]));
        helper.setSubject(subject);
        helper.setText(html, true);
        mailSender.send(message);
        log.info("[邮件提醒] 已发送告警邮件：{} → {}", subject, toList);
    }

    private List<String> parseReceivers(String raw) {
        if (!StringUtils.hasText(raw)) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
    }
}
