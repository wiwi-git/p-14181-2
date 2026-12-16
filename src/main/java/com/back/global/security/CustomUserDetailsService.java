package com.back.global.security;

import com.back.domain.member.member.entity.Member;
import com.back.domain.member.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * username으로 회원을 찾아 시큐리티용 사용자(UserDetails)로 돌려준다.
 * <p>
 * 원래는 폼 로그인에서 "이 아이디가 우리 회원이 맞나?"를 확인하는 용도지만,
 * REST API 방식인 우리는 인증을 필터에서 직접 하므로 운영 코드에서는 쓰지 않는다.
 * 테스트의 @WithUserDetails("user1")가 이 서비스로 회원을 불러와 인증된 상태를 만든다.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final MemberService memberService;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Member member = memberService.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("사용자를 찾을 수 없습니다."));

        return new SecurityUser(
                member.getId(),
                member.getUsername(),
                member.getName(),
                member.getAuthorities()
        );
    }
}
