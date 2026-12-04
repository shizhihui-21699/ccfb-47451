package com.aqcs.rule;

import com.aqcs.entity.EpidemicArea;
import com.aqcs.enums.AreaLevel;
import com.aqcs.enums.AreaStatus;
import com.aqcs.mapper.EpidemicAreaMapper;
import com.aqcs.service.SysConfigService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * R1 疫区/受威胁区限制（对应《动物检疫管理办法》封锁期间禁止调运要求的简化）：
 * - 产地位于疫区(封锁区)：硬性阻断，显示预计解除时间；
 * - 产地位于受威胁区：按参数 threatened.area.blocked 决定阻断或警示；
 * - 已实际解除的区域不再限制。
 */
@Component
@RequiredArgsConstructor
public class EpidemicAreaRule implements QuarantineRule {

    private final EpidemicAreaMapper epidemicAreaMapper;
    private final SysConfigService configService;

    @Override
    public String code() {
        return "R1_EPIDEMIC_AREA";
    }

    @Override
    public String name() {
        return "疫区封锁限制";
    }

    @Override
    public RuleIssue evaluate(RuleContext ctx) {
        String countyCode = ctx.getApplication().getOriginCountyCode();
        List<EpidemicArea> areas = epidemicAreaMapper.selectList(
                new LambdaQueryWrapper<EpidemicArea>()
                        .eq(EpidemicArea::getCountyCode, countyCode)
                        .eq(EpidemicArea::getStatus, AreaStatus.ACTIVE));
        if (areas.isEmpty()) {
            return null;
        }
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        for (EpidemicArea area : areas) {
            String lift = area.getExpectedLiftTime() == null ? "待定"
                    : area.getExpectedLiftTime().format(fmt);
            if (area.getLevel() == AreaLevel.EPIDEMIC) {
                return RuleIssue.block(code(), name(),
                        String.format("产地%s处于%s疫区封锁范围(%s)，封锁预计解除时间：%s，解除前禁止调出",
                                area.getCountyName(), area.getDiseaseName(),
                                area.getBlockScope(), lift));
            }
            if (area.getLevel() == AreaLevel.THREATENED) {
                String msg = String.format("产地%s处于%s受威胁区，封锁预计解除时间：%s",
                        area.getCountyName(), area.getDiseaseName(), lift);
                if (configService.getBool("threatened.area.blocked")) {
                    return RuleIssue.block(code(), name(), msg + "，按本地规定受威胁区暂停调出");
                }
                return RuleIssue.warn(code(), name(), msg + "，请确认调出限制后办理");
            }
        }
        // 预计解除时间已过但未登记实际解除，给出数据维护提示
        boolean staleLift = areas.stream()
                .anyMatch(a -> a.getExpectedLiftTime() != null
                        && a.getExpectedLiftTime().isBefore(LocalDateTime.now()));
        return staleLift
                ? RuleIssue.warn(code(), name(), "存在已过预计解除时间但未登记解除的封锁记录，请管理员核实")
                : null;
    }
}
