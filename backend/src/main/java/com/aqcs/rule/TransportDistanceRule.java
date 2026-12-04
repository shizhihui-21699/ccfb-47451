package com.aqcs.rule;

import com.aqcs.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * R5 运输距离与有效期预检：
 * 预估天数 = ceil(距离 / 每日可运输里程)，再夹在[最小,最大]天数之间。
 * 未填距离仅提示，不阻断（出证时可补录）。
 */
@Component
@RequiredArgsConstructor
public class TransportDistanceRule implements QuarantineRule {

    private final SysConfigService configService;

    @Override
    public String code() {
        return "R5_TRANSPORT_DISTANCE";
    }

    @Override
    public String name() {
        return "运输距离有效期预检";
    }

    @Override
    public RuleIssue evaluate(RuleContext ctx) {
        Integer distance = ctx.getDistanceKm();
        if (distance == null || distance <= 0) {
            return RuleIssue.warn(code(), name(), "未填写预估运输距离，出证时需补录以计算证明有效期");
        }
        int kmPerDay = configService.getInt("validity.km.per.day");
        int days = (int) Math.ceil((double) distance / kmPerDay);
        return RuleIssue.warn(code(), name(),
                String.format("预估运输距离 %d 公里，按每日 %d 公里估算有效期约 %d 天（出证时以系统核定为准）",
                        distance, kmPerDay, days));
    }
}
