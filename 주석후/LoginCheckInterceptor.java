package com.library.project.library.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.log4j.Log4j2;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 로그인 여부를 검사하는 인터셉터
 *
 * 로그인이 필요한 페이지에 비로그인 상태로 접근하면
 * 로그인 페이지로 redirect 시키고, 원래 가려던 URL(dest)을 세션에 저장해둔다.
 * 로그인 성공 후 loginPost()에서 dest를 꺼내 원래 목적지로 자동 이동시킨다.
 *
 * 등록 위치: CustomServletConfig.addInterceptors()
 * 적용 경로: /member/**, /user_rentals, /apply/myFacilityList, /mypage/apply-list 등
 * 제외 경로: /member/login, /member/join, /member/checkId, /js/**, /css/** 등
 *
 * 동작 흐름 예시:
 *   비로그인 상태에서 /member/mypage 접근
 *     → preHandle() 실행
 *       → 세션에 loginInfo 없음 확인
 *         → dest = "/member/mypage" 세션에 저장
 *           → /member/login 으로 redirect
 *             → 로그인 성공
 *               → loginPost() 에서 dest 꺼내 /member/mypage 로 이동
 */
@Log4j2  // Lombok: log 변수 자동 생성 (Log4j2 기반 로거)
public class LoginCheckInterceptor implements HandlerInterceptor {

    /**
     * 컨트롤러 실행 전에 호출되는 메서드
     * true 반환 → 요청을 컨트롤러까지 통과
     * false 반환 → 여기서 차단, 컨트롤러 실행 안 됨
     *
     * @param request  클라이언트의 HTTP 요청 객체
     * @param response 서버의 HTTP 응답 객체
     * @param handler  처리할 컨트롤러 메서드 정보 (여기선 미사용)
     * @return true: 요청 통과 / false: 요청 차단
     * @throws Exception redirect 등 IO 예외 발생 가능
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        log.info("--- 로그인 체크 인터셉터 실행 ---");

        // ── [1] 캐시 금지 헤더 설정 (뒤로가기 방지) ────────────────────────────────
        // 로그아웃 후 브라우저 뒤로가기를 누르면 브라우저 캐시에서 이전 페이지를
        // 그대로 보여주는 문제가 생길 수 있음.
        // 아래 헤더를 설정하면 브라우저가 이 페이지를 캐시하지 않아서 뒤로가기 시
        // 반드시 서버에 재요청하게 되고, 인터셉터가 다시 실행되어 로그인 여부를 재검사함.
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate"); // HTTP 1.1
        response.setHeader("Pragma", "no-cache");                                   // HTTP 1.0 호환
        response.setDateHeader("Expires", 0);                                       // 프록시 캐시 만료 즉시 처리

        // ── [2] 세션 가져오기 ────────────────────────────────────────────────────────
        // getSession(false): 기존 세션이 있으면 반환, 없으면 null 반환 (새 세션 생성 안 함)
        // getSession(true) 또는 getSession(): 없으면 새 세션 생성
        // → 여기서 false 를 쓰는 이유: 로그인 안 한 사용자에게 불필요한 세션을 만들지 않기 위해
        HttpSession session = request.getSession(false);

        // 디버깅용 로그: 세션 상태 확인
        log.info("세션 ID: " + (session != null ? session.getId() : "없음"));
        log.info("세션 만료시간(초): " + (session != null ? session.getMaxInactiveInterval() : "없음"));
        log.info("loginInfo: " + (session != null ? session.getAttribute("loginInfo") : "없음"));

        // ── [3] 로그인 여부 체크 ────────────────────────────────────────────────────
        // 세션 자체가 없거나, 세션은 있지만 loginInfo가 저장되지 않은 경우 → 비로그인 상태
        if (session == null || session.getAttribute("loginInfo") == null) {
            log.info("로그인 정보 없음! 로그인 페이지로 이동합니다.");

            // ── [4] dest(목적지) 저장 ────────────────────────────────────────────────
            // 핵심 기능: 로그인 후 원래 가려던 페이지로 자동 이동시키기 위해
            // 현재 요청 URL을 세션에 "dest"로 저장해둠
            //
            // 예) 비로그인 상태에서 /member/mypage 접근 시:
            //   dest = "/member/mypage" 세션 저장
            //     → /member/login 으로 redirect
            //       → 로그인 성공
            //         → loginPost() 에서 session.getAttribute("dest") 로 꺼내서
            //           /member/mypage 로 자동 이동

            // getSession(true): dest를 저장할 새 세션 생성 (기존 세션이 없을 때를 대비)
            HttpSession newSession = request.getSession(true);

            // 현재 요청 URI 조합
            // getRequestURI()    : 경로 부분만 반환 (예: /member/mypage)
            // getQueryString()   : 쿼리스트링 반환  (예: page=2&size=10), 없으면 null
            // → 쿼리스트링이 있으면 "?" 붙여서 합침 (예: /board/list?page=2)
            String dest = request.getRequestURI() +
                    (request.getQueryString() != null ? "?" + request.getQueryString() : "");

            // ── [5] dest 저장 제외 조건 ──────────────────────────────────────────────
            // 정적 파일(.css, .js 등)이나 로그인/회원가입/메인 페이지는
            // dest로 저장할 의미가 없으므로 필터링
            // → 저장하면 로그인 후 CSS 파일 URL이나 메인으로 튕기는 문제 발생
            if (!dest.contains(".css") && !dest.contains(".js") && !dest.contains(".ico")
                    && !dest.contains(".png") && !dest.contains(".jpg")
                    && !dest.equals("/member/login")   // 로그인 페이지 자체는 dest로 저장 불필요
                    && !dest.equals("/member/join")    // 회원가입 페이지도 저장 불필요
                    && !dest.equals("/")) {            // 메인 페이지도 저장 불필요
                newSession.setAttribute("dest", dest); // 세션에 목적지 URL 저장
            }

            // 로그인 페이지로 강제 이동
            response.sendRedirect("/member/login");
            return false; // 컨트롤러 실행 차단
        }

        // loginInfo가 세션에 있으면 → 로그인된 상태이므로 컨트롤러로 통과
        return true;
    }
}

/*
 * ========== LoginCheckInterceptor 변경 이력 ==========
 *
 * [최초 작성]
 * 1. preHandle()
 *    - 캐시 금지 헤더 3종 설정 (뒤로가기 시 서버 재검증 강제)
 *    - getSession(false) 로 기존 세션만 조회 (불필요한 세션 생성 방지)
 *    - session == null || loginInfo == null → 비로그인 판단
 *    - dest 기능: 원래 요청 URI + 쿼리스트링을 세션에 저장 후 로그인 페이지로 redirect
 *    - dest 저장 제외: 정적 파일(.css .js .ico .png .jpg), /member/login, /member/join, /
 *
 * ========== LoginCheckInterceptor 메서드 목록 ==========
 * - preHandle() : 로그인 필요 URL 진입 전 실행
 *                 → 캐시 금지 헤더 설정 (뒤로가기 방지)
 *                 → 세션에 loginInfo 없음 → dest 저장 후 /member/login redirect (false 반환)
 *                 → 세션에 loginInfo 있음 → 컨트롤러로 통과 (true 반환)
 *
 * ========== 참고 ==========
 * - dest 기능은 loginPost() 에서 session.getAttribute("dest") 로 꺼내 사용
 * - getSession(false) : 세션 없으면 null 반환 (새 세션 생성 X)
 * - getSession(true)  : 세션 없으면 새로 생성 (dest 저장 시 사용)
 * - Cache-Control 헤더: 뒤로가기 시 브라우저가 서버에 재요청하도록 강제
 *   → 로그아웃 후 뒤로가기를 눌러도 인터셉터가 재실행되어 로그인 페이지로 이동
 */