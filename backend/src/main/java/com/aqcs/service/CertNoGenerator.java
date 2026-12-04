package com.aqcs.service;

import com.aqcs.entity.AnimalCert;
import com.aqcs.enums.CertType;
import com.aqcs.mapper.AnimalCertMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 检疫证明编号生成（简化版）：
 * 前缀(动物A/动物B) + 6位县行政区划代码(本系统取产地代码，不足补0) + yyyyMMdd + 当日4位顺序号。
 * 真实生产环境应替换为省级电子出证平台的统一号段分配。
 */
@Service
@RequiredArgsConstructor
public class CertNoGenerator {

    private final AnimalCertMapper certMapper;
    private final SysConfigService configService;

    public synchronized String next(CertType type, String originCountyCode) {
        String prefix = type == CertType.ANIMAL_A
                ? configService.get("cert.no.prefix.animalA")
                : configService.get("cert.no.prefix.animalB");
        String county = originCountyCode == null ? "000000" : originCountyCode;
        county = String.format("%-6s", county).replace(' ', '0');
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String baseNo = prefix + county + datePart;
        Long count = certMapper.selectCount(
                new LambdaQueryWrapper<AnimalCert>().likeRight(AnimalCert::getCertNo, baseNo));
        int seq = (count == null ? 0 : count.intValue()) + 1;
        return baseNo + String.format("%04d", seq);
    }
}
