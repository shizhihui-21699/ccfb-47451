package com.aqcs.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 检疫证明有效期计算（简化规则）：
 * 有效天数 = ceil(距离 / 每日里程)，夹在 [min, max] 之间；
 * 起止时间 = 出证时刻 ~ 出证时刻 + 有效天数（当日生效）。
 */
@Service
@RequiredArgsConstructor
public class CertValidityService {

    private final SysConfigService configService;

    public int calcValidDays(Integer distanceKm) {
        int max = configService.getInt("validity.max.days");
        int min = configService.getInt("validity.min.days");
        int kmPerDay = configService.getInt("validity.km.per.day");
        if (distanceKm == null || distanceKm <= 0) {
            return min;
        }
        int days = (int) Math.ceil((double) distanceKm / kmPerDay);
        return Math.max(min, Math.min(max, days));
    }

    public LocalDateTime calcValidUntil(LocalDateTime issueTime, Integer distanceKm) {
        int days = calcValidDays(distanceKm);
        return issueTime.plus(days, ChronoUnit.DAYS);
    }
}
