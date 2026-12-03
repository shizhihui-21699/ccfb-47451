package org.ahsi.qcert;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * 产地检疫出证系统启动类。
 *
 * <p>业务主线：养殖户申报出栏 → 监督所受理 → 官方兽医现场检疫（规则引擎校验）
 * → 出具《动物检疫合格证明》(动物A跨省 / 动物B省内) → 跨省落地报告与隔离观察
 * → 途中换车登记 / 分批拆证。</p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class QcertApplication {

    public static void main(String[] args) {
        SpringApplication.run(QcertApplication.class, args);
    }
}
