package org.ahsi.qcert.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 系统用户（养殖户、官方兽医、管理员、目的地接收方）。 */
@Getter
@Setter
@Entity
@Table(name = "sys_user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 64)
    private String username;

    /** SHA-256(salt + password) 十六进制。演示系统，生产应使用 BCrypt。 */
    @Column(nullable = false, length = 128)
    private String passwordHash;

    @Column(nullable = false, length = 32)
    private String salt;

    @Column(nullable = false, length = 64)
    private String realName;

    /** Role 枚举名。 */
    @Column(nullable = false, length = 16)
    private String role;

    @Column(length = 128)
    private String orgName;

    @Column(length = 32)
    private String phone;

    @Column(nullable = false)
    private Boolean enabled = true;

    private LocalDateTime createdAt;
}
