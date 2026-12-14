package com.back.global.jpa.entity;

import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.proxy.HibernateProxy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

import static jakarta.persistence.GenerationType.IDENTITY;

@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Getter
public abstract class BaseEntity {
    @Id
    @GeneratedValue(strategy = IDENTITY)
    @Setter(AccessLevel.PROTECTED)
    private int id;

    @CreatedDate
    private LocalDateTime createDate;

    @LastModifiedDate
    private LocalDateTime modifyDate;

    // 지연로딩(LAZY)된 연관 엔티티는 Hibernate 프록시 객체라서 getClass()가 실제 엔티티와 다르다.
    // 그래서 프록시든 실제 엔티티든 저장된 ID로 비교한다.
    @Override
    public final boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof BaseEntity that)) return false;
        return persistentId(this) == persistentId(that);
    }

    @Override
    public final int hashCode() {
        return Integer.hashCode(persistentId(this));
    }

    private static int persistentId(BaseEntity entity) {
        var initializer = HibernateProxy.extractLazyInitializer(entity);
        return initializer == null ? entity.id : (Integer) initializer.getInternalIdentifier();
    }
}