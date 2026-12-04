package com.aqcs.service;

import com.aqcs.entity.SysConfig;
import com.aqcs.mapper.SysConfigMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CertValidityServiceTest {

    @Mock
    private SysConfigMapper configMapper;
    @InjectMocks
    private SysConfigService configService;
    private CertValidityService validityService;

    @BeforeEach
    void setUp() {
        // 默认参数：1~7 天，每日 500 公里
        when(configMapper.selectOne(any())).thenAnswer(inv -> {
            SysConfig c = new SysConfig();
            String key = inv.getArgument(0).toString();
            // 用 DEFAULTS 兜底模拟库中无记录
            c.setConfigValue(SysConfigService.DEFAULTS.entrySet().stream()
                    .filter(e -> key.contains(e.getKey())).map(e -> e.getValue()).findFirst().orElse(null));
            return c.getConfigValue() == null ? null : c;
        });
        validityService = new CertValidityService(configService);
    }

    @Test
    void days_clampedToMin() {
        assertEquals(1, validityService.calcValidDays(100));
    }

    @Test
    void days_byDistance() {
        // 1200 / 500 = 2.4 -> ceil 3
        assertEquals(3, validityService.calcValidDays(1200));
    }

    @Test
    void days_clampedToMax() {
        // 5000 / 500 = 10 -> 夹到上限 7
        assertEquals(7, validityService.calcValidDays(5000));
    }

    @Test
    void nullDistance_usesMin() {
        assertEquals(1, validityService.calcValidDays(null));
    }

    @Test
    void validUntil_addsDays() {
        LocalDateTime from = LocalDateTime.of(2026, 12, 5, 10, 0);
        assertEquals(LocalDateTime.of(2026, 12, 8, 10, 0),
                validityService.calcValidUntil(from, 1200));
    }
}
