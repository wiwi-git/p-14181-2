package com.back.global.rq;

import com.back.domain.member.member.entity.Member;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

// 여러 컨트롤러에서 공통으로 쓰는 요청 관련 기능을 모아두는 클래스
// @RequestScope : HTTP 요청마다 새로운 인스턴스가 만들어지고, 요청이 끝나면 사라진다.
@Component
@RequestScope
public class Rq {
    public Member getActor() {
        return null;
    }
}
