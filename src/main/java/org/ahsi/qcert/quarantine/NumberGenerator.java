package org.ahsi.qcert.quarantine;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** 业务单号生成（数据库序列，按 key 递增）。 */
@Service
@RequiredArgsConstructor
public class NumberGenerator {

    private final BizSequenceRepository sequenceRepository;

    @Transactional
    public long next(String key) {
        BizSequence seq = sequenceRepository.findById(key).orElseGet(() -> {
            BizSequence s = new BizSequence();
            s.setSeqKey(key);
            s.setNextVal(1L);
            return sequenceRepository.save(s);
        });
        long value = seq.getNextVal();
        seq.setNextVal(value + 1);
        sequenceRepository.save(seq);
        return value;
    }

    /** 申报号：SB + yyyyMMdd + 4 位日序列。 */
    public String applyNo() {
        String day = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        return "SB" + day + String.format("%04d", next("APPLY_" + day));
    }

    /**
     * 检疫证明编号：证种(A/B) + 产地县码(6) + 年份后两位 + 4 位序列。
     * 例：A371327260001（动物A，莒南县，2026 年第 1 号）。
     */
    public String certNo(String certType, String countyCode) {
        String yy = String.format("%02d", LocalDate.now().getYear() % 100);
        long n = next("CERT_" + certType + "_" + countyCode + "_" + yy);
        return certType + countyCode + yy + String.format("%04d", n);
    }

    /** 检测报告号：JC + yyyyMMdd + 4 位序列。 */
    public String testReportNo() {
        String day = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        return "JC" + day + String.format("%04d", next("TEST_" + day));
    }
}
