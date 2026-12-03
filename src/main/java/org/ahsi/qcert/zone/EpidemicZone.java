package org.ahsi.qcert.zone;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 动物疫情管控区（疫区 / 受威胁区）。
 * 系统按封锁范围（regionCode，可到县或乡镇）与封锁起止时间自动判定当前是否受限；
 * 也可由管理员手工解除（status=LIFTED + liftedAt）。
 */
@Getter
@Setter
@Entity
@Table(name = "epidemic_zone")
public class EpidemicZone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 封锁令/公告编号，如 莒防指〔2026〕8号。 */
    @Column(length = 64)
    private String zoneNo;

    /** 管控区名称，如 坪上镇非洲猪瘟疫区。 */
    @Column(nullable = false, length = 128)
    private String name;

    /** 病种，如 非洲猪瘟 / 口蹄疫。 */
    @Column(length = 64)
    private String disease;

    /** 封锁范围对应的行政区划代码（县或乡镇）。 */
    @Column(nullable = false, length = 12)
    private String regionCode;

    @Column(length = 64)
    private String regionName;

    /** 封锁范围文字描述。 */
    @Column(length = 512)
    private String scopeDesc;

    /** ZoneMode 枚举名：LOCK_ALL / CROSS_ONLY。 */
    @Column(nullable = false, length = 16)
    private String mode;

    /** 封锁针对的易感畜种（AnimalType 名逗号分隔）；为空表示所有易感动物。 */
    @Column(length = 128)
    private String targetAnimalTypes;

    /** ACTIVE 封锁中 / LIFTED 已解除。 */
    @Column(nullable = false, length = 16)
    private String status = "ACTIVE";

    @Column(nullable = false)
    private LocalDateTime lockStart;

    /** 计划解除时间；为空表示以官方解除公告为准（手工解除）。 */
    private LocalDateTime lockEnd;

    private LocalDateTime liftedAt;

    @Column(length = 512)
    private String liftNote;

    private LocalDateTime createdAt;
}
