package com.library.project.library.config;

import com.library.project.library.dto.MemberDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.log4j.Log4j2;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 관리자 전용 페이지 접근을 제어하는 인터셉터
 *
 * HandlerInterceptor를 구현하여 컨트롤러 실행 전에 가로채서 권한을 검사한다.
 * WebMvcConfigurer(AppConfig 등)에 등록된 URL 패턴에 해당하는 요청이 들어올 때마다
 * preHandle()이 자동으로 호출된다.
 *
 * 동작 순서:
 *   클라이언트 요청
 *     → DispatcherServlet
 *       → AdminCheckInterceptor.preHandle()  ← 여기서 권한 검사
 *         → (통과 시) Controller 실행
 */
@Log4j2  // Lombok: log 변수를 자동 생성 (Log4j2 기반 로거)
public class AdminCheckInterceptor implements HandlerInterceptor {

    /**
     * 컨트롤러 실행 전에 호출되는 메서드
     * true 반환 시 → 요청을 컨트롤러까지 통과시킴
     * false 반환 시 → 요청을 여기서 차단하고 컨트롤러로 넘어가지 않음
     *
     * @param request  클라이언트의 HTTP 요청 객체 (세션, 파라미터 등 포함)
     * @param response 서버의 HTTP 응답 객체 (redirect 등에 사용)
     * @param handler  요청을 처리할 컨트롤러 메서드 정보 (여기선 사용 안 함)
     * @return true: 요청 통과 / false: 요청 차단
     * @throws Exception redirect 등 IO 예외 발생 가능
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        log.info("--- 관리자 체크 인터셉터 실행 ---");

        // 현재 요청에 연결된 세션을 가져옴
        // getSession()은 세션이 없으면 새로 만들고, getSession(false)는 없으면 null 반환
        HttpSession session = request.getSession();

        // 세션에서 로그인 정보를 꺼냄
        // 로그인 시 loginPost()에서 session.setAttribute("loginInfo", memberDTO)로 저장해 둔 값
        MemberDTO loginInfo = (MemberDTO) session.getAttribute("loginInfo");

        // 1. 로그인 안 했으면 로그인 페이지로
        // loginInfo가 null이면 로그인을 안 한 상태이므로 로그인 페이지로 강제 이동
        if (loginInfo == null) {
            response.sendRedirect("/member/login");
            return false;  // 컨트롤러로 넘어가지 않고 여기서 요청 차단
        }

        // 2. ADMIN이 아니면 메인 페이지로
        // 로그인은 했지만 role이 "ADMIN"이 아닌 일반 회원이면 메인으로 강제 이동
        // "ADMIN".equals(loginInfo.getRole()) 형태로 쓰는 이유:
        //   → loginInfo.getRole()이 null이어도 NullPointerException이 발생하지 않음
        if (!"ADMIN".equals(loginInfo.getRole())) {
            log.warn("관리자 아님! 접근 차단: " + loginInfo.getMid());  // 누가 접근 시도했는지 경고 로그
            response.sendRedirect("/");
            return false;  // 컨트롤러로 넘어가지 않고 여기서 요청 차단
        }

        // 로그인 O + role == "ADMIN" → 관리자 확인 완료, 요청을 컨트롤러로 통과시킴
        return true;
    }
}

/*
 * ========== AdminCheckInterceptor 변경 이력 ==========
 *
 * [최초 작성]
 * 1. preHandle()
 *    - 세션에서 loginInfo(MemberDTO) 조회
 *    - loginInfo == null → 비로그인 → /member/login 으로 redirect
 *    - role != "ADMIN"  → 일반회원 → / (메인) 으로 redirect
 *    - 두 조건 모두 통과 시 → true 반환 (컨트롤러 실행 허용)
 *
 * ========== AdminCheckInterceptor 메서드 목록 ==========
 * - preHandle() : 모든 관리자 URL 요청 진입 전 실행
 *                 → 비로그인 시  /member/login redirect (false 반환)
 *                 → 일반회원 시  / redirect             (false 반환)
 *                 → 관리자 확인  컨트롤러로 통과         (true 반환)
 */