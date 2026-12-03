package org.ahsi.qcert.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 业务规则可调参数。 */
@Data
@Component
@ConfigurationProperties(prefix = "qcert.rules")
public class QcertProperties {

    /** 种用/乳用检测报告有效期（天）。 */
    private int testValidDays = 90;

    /** 到达目的地后落地报告时限（小时）。 */
    private int arrivalReportHours = 24;

    /** 跨省种用/乳用隔离观察天数。 */
    private int observationDaysBreedingDairy = 45;

    /** 跨省继续饲养动物隔离观察天数。 */
    private int observationDaysFeeding = 14;

    /** 证明临期预警天数。 */
    private int certExpiringSoonDays = 3;
}
