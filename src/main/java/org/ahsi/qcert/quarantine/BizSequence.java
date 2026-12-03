package org.ahsi.qcert.quarantine;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** 业务单号序列（按 key 取号，演示系统单实例足够）。 */
@Getter
@Setter
@Entity
@Table(name = "biz_sequence")
public class BizSequence {

    @Id
    @Column(length = 64)
    private String seqKey;

    @Column(nullable = false)
    private Long nextVal = 1L;
}
