package com.library.project.library.config;

import com.library.project.library.dto.MemberDTO;
import com.library.project.library.exception.NotLoginException;
import jakarta.annotation.Nullable;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

/**
 * 세션에서 로그인 정보를 꺼내는 작업을 공통으로 처리하는 헬퍼 클래스
 *
 * 여러 컨트롤러에서 세션의 loginInfo를 꺼낼 때마다
 * (MemberDTO) session.getAttribute("loginInfo") 코드를 반복 작성하는 것을 방지하고,
 * 로그인 필수 여부에 따라 두 가지 메서드로 분리하여 일관된 처리를 제공한다.
 *
 * @Component: Spring 빈으로 등록 → 필요한 컨트롤러/서비스에서 @Autowired 또는
 *             @RequiredArgsConstructor로 주입받아 사용
 *
 * 사용 패턴:
 *   로그인 여부에 상관없이 정보가 필요할 때 → getMemberInfo()       (null 가능)
 *   반드시 로그인이 필요한 기능에서       → getRequiredMemberInfo() (null이면 예외 발생)
 */
@Component // Spring 빈으로 등록 (컨트롤러/서비스에서 주입받아 사용 가능)
public class SessionHelper {

    /**
     * 세션에서 로그인 정보(MemberDTO)를 꺼내 반환하는 메서드
     *
     * 로그인 상태이면 MemberDTO 반환, 비로그인 상태이면 null 반환
     * → null 반환 가능성이 있으므로 호출부에서 null 체크 필요
     * → 로그인 여부와 상관없이 회원 정보가 있으면 활용하고 싶을 때 사용
     *
     * 사용 예시:
     *   MemberDTO loginInfo = sessionHelper.getMemberInfo(session);
     *   if (loginInfo != null) { ... }
     *
     * @param session 현재 요청의 HttpSession
     * @return 로그인된 회원의 MemberDTO, 비로그인 시 null
     */
    public MemberDTO getMemberInfo(HttpSession session) {
        // 세션에서 "loginInfo" 키로 저장된 MemberDTO를 꺼냄
        // loginPost()에서 session.setAttribute("loginInfo", memberDTO)로 저장한 값
        MemberDTO loginInfo = (MemberDTO) session.getAttribute("loginInfo");
        return loginInfo; // 로그인 안 했으면 null 반환
    }

    /**
     * 세션에서 로그인 정보를 꺼내되, 비로그인 상태이면 예외를 발생시키는 메서드
     *
     * 로그인이 반드시 필요한 기능(예: 도서 추천, 대출 신청 등)에서 사용
     * → null 체크를 호출부마다 반복하지 않고 이 메서드 하나로 일관되게 처리
     * → 예외 발생 시 NotLoginException을 던지고, 이를 ExceptionHandler에서 처리
     *
     * 사용 예시:
     *   MemberDTO loginInfo = sessionHelper.getRequiredMemberInfo(session);
     *   // 이 아래 코드는 loginInfo가 반드시 non-null임이 보장됨
     *   String mid = loginInfo.getMid();
     *
     * @param session 현재 요청의 HttpSession
     * @return 로그인된 회원의 MemberDTO (항상 non-null)
     * @throws NotLoginException 세션에 loginInfo가 없을 경우 (비로그인 상태)
     */
    public MemberDTO getRequiredMemberInfo(HttpSession session) {
        MemberDTO loginInfo = getMemberInfo(session); // 위의 getMemberInfo() 재사용

        // loginInfo가 null이면 비로그인 상태 → NotLoginException 발생
        // 인터셉터가 없는 엔드포인트이거나 AJAX 요청처럼 redirect가 불가한 상황에서
        // 로그인 여부를 예외로 처리할 때 유용
        if (loginInfo == null) {
            throw new NotLoginException(); // 전역 ExceptionHandler에서 처리 권장
        }

        return loginInfo; // non-null 보장
    }
}

/*
 * ========== SessionHelper 변경 이력 ==========
 *
 * [최초 작성]
 * 1. getMemberInfo()
 *    - 세션에서 "loginInfo" 키의 MemberDTO를 꺼내 반환
 *    - 비로그인 시 null 반환 (호출부에서 null 체크 필요)
 *
 * 2. getRequiredMemberInfo()
 *    - getMemberInfo() 재사용 후 null이면 NotLoginException 발생
 *    - 로그인이 반드시 필요한 기능에서 사용 (추천하기 등)
 *
 * ========== SessionHelper 메서드 목록 ==========
 * - getMemberInfo()         : 세션에서 loginInfo 조회 → null 반환 가능
 *                             로그인 여부 무관하게 회원 정보가 필요할 때 사용
 *
 * - getRequiredMemberInfo() : 세션에서 loginInfo 조회 → null이면 NotLoginException 발생
 *                             로그인이 반드시 필요한 기능에서 사용 (추천, 대출 신청 등)
 *
 * ========== 참고 ==========
 * - @Component    : Spring 빈 등록 → @RequiredArgsConstructor 또는 @Autowired 로 주입
 * - loginInfo 저장 위치: MemberController.loginPost() → session.setAttribute("loginInfo", memberDTO)
 * - NotLoginException 처리: 전역 @ExceptionHandler 또는 @ControllerAdvice 에서 처리 권장
 *   예) 로그인 페이지로 redirect 또는 AJAX 응답으로 401 상태코드 반환
 */