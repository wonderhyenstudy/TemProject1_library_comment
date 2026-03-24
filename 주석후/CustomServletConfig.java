package com.library.project.library.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC 전체 설정을 담당하는 핵심 설정 클래스
 *
 * 역할 두 가지:
 *   1. 정적 리소스(JS, CSS 등) URL 매핑 설정
 *   2. 인터셉터(관리자 체크 / 로그인 체크) 등록 및 적용 경로 설정
 *
 * @EnableWebMvc 를 붙이면 Spring MVC 자동 설정이 비활성화되고
 * 이 클래스가 MVC 설정 전체를 직접 담당하게 된다.
 * → 그래서 addResourceHandlers()에서 정적 리소스를 명시적으로 등록해야 함
 *   (안 하면 JS, CSS 등이 404 발생)
 */
@Configuration   // Spring 설정 클래스 선언 → 애플리케이션 시작 시 자동으로 읽어들임
@EnableWebMvc    // Spring MVC 기능 수동 활성화 → 자동 설정(Auto Configuration) 비활성화
public class CustomServletConfig implements WebMvcConfigurer {

    /**
     * 정적 리소스 URL 패턴과 실제 파일 위치를 매핑하는 메서드
     *
     * @EnableWebMvc 사용 시 Spring Boot 자동 정적 리소스 설정이 꺼지므로
     * 이 메서드에서 직접 각 경로를 등록해줘야 한다.
     * "classpath:/static/" 은 src/main/resources/static/ 폴더를 가리킨다.
     *
     * @param registry 리소스 핸들러를 등록하는 레지스트리 객체
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        // [JS 파일 매핑]
        // 브라우저에서 /js/** 로 요청 시 → src/main/resources/static/js/ 에서 파일 탐색
        // 예) GET /js/booklist.js → static/js/booklist.js 파일 응답
        registry.addResourceHandler("/js/**")
                .addResourceLocations("classpath:/static/js/");

        // [CSS 파일 매핑]
        // 브라우저에서 /css/** 로 요청 시 → src/main/resources/static/css/ 에서 파일 탐색
        // 예) GET /css/admin_style.css → static/css/admin_style.css 파일 응답
        registry.addResourceHandler("/css/**")
                .addResourceLocations("classpath:/static/css/");

        // [그 외 모든 정적 자원 매핑]
        // 위 /js/**, /css/** 에 매칭되지 않은 나머지 요청을 static/ 최상위에서 탐색
        // 예) GET /favicon.ico → static/favicon.ico 파일 응답
        // 주의: 이 핸들러는 가장 마지막에 등록해야 함
        //       → 먼저 등록된 /js/**, /css/** 이 우선 매칭되고 나머지만 여기서 처리
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/");
    }

    /**
     * 인터셉터를 등록하고 적용/제외 경로를 설정하는 메서드
     *
     * 인터셉터 실행 순서: 등록 순서대로 실행됨
     *   1순위 → AdminCheckInterceptor  (관리자 전용 페이지 보호)
     *   2순위 → LoginCheckInterceptor  (로그인 필요 페이지 보호)
     *
     * @param registry 인터셉터를 등록하는 레지스트리 객체
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {

        // ================================================================
        // [1] 관리자 인터셉터 (AdminCheckInterceptor)
        // 관리자만 접근 가능한 URL 패턴에만 적용
        // 내부 동작: 세션에서 loginInfo 확인 → role == "ADMIN" 인지 검사
        // ================================================================
        registry.addInterceptor(new AdminCheckInterceptor())
                .addPathPatterns(
                        "/rentals",        // 전체 대출 관리 (관리자 전용)
                        "/notice/register" // 공지사항 등록 (관리자 전용)
                );

        // ================================================================
        // [2] 로그인 체크 인터셉터 (LoginCheckInterceptor)
        // 로그인한 사용자만 접근 가능한 URL 패턴에 적용
        // 내부 동작: 세션에서 loginInfo 확인 → null이면 로그인 페이지로 redirect
        // ================================================================
        registry.addInterceptor(new LoginCheckInterceptor())
                .addPathPatterns(
                        // 로그인이 필요한 URL 목록 (아래 excludePathPatterns 제외)
                        "/member/**",            	// 회원 관련 모든 페이지 (수정, 마이페이지 등)
                        "/user_rentals",         	// 나의 대출 내역
                        "/member/inquiryLis",    	// 나의 문의 내역
                        "/member/applyMyWishBookk", // 나의 희망도서 
                        "/member/myFacilityList", 	// 나의 시설 예약
                        "/member/apply-list"     	// 나의 행사 강좌
                )
                .excludePathPatterns(
                        // ── 로그인 없이 접근 허용할 URL 목록 ──────────────────────────
                        // /member/** 로 인터셉터를 걸었지만,
                        // 로그인/회원가입/찾기 등은 비로그인 상태에서도 접근 가능해야 하므로 제외

                        "/",                     // 메인 페이지
                        "/member/login",         // 로그인 페이지
                        "/member/join",          // 회원가입 페이지
                        "/member/checkId",       // 아이디 중복 체크 (AJAX, 회원가입 시 필요)
                        "/member/checkEmail",    // 이메일 중복 체크 (AJAX, 회원가입 시 필요)
                        "/member/find",          // 아이디/비밀번호 찾기 페이지
                        "/member/find-id",       // 아이디 찾기 처리
                        "/member/find-pw-page",  // 비밀번호 찾기 본인확인 페이지
                        "/member/find-pw",       // 비밀번호 찾기 처리
                        "/member/reset-pw",      // 비밀번호 재설정 페이지
                        "/member/change-pw",     // 비밀번호 변경 처리

                        // ── 정적 리소스 제외 (인터셉터 대상 아님) ──────────────────────
                        "/js/**",                // JS 파일 요청
                        "/css/**",               // CSS 파일 요청
                        "/favicon.ico"           // 브라우저 자동 요청 아이콘
                );
    }
}

/*
 * ========== CustomServletConfig 변경 이력 ==========
 *
 * [최초 작성]
 * 1. addResourceHandlers()
 *    - @EnableWebMvc 로 인해 자동 정적 리소스 설정이 꺼지므로 직접 등록
 *    - /js/**  → classpath:/static/js/
 *    - /css/** → classpath:/static/css/
 *    - /**     → classpath:/static/ (위에서 매칭 안 된 나머지)
 *
 * 2. addInterceptors()
 *    - AdminCheckInterceptor : /rentals, /notice/register 에만 적용
 *    - LoginCheckInterceptor : /member/**, /user_rentals 등에 적용
 *      - excludePathPatterns 로 로그인/회원가입/찾기/정적자원 제외
 *
 * ========== CustomServletConfig 메서드 목록 ==========
 * - addResourceHandlers() : 정적 리소스 URL 매핑
 *                           /js/**  → static/js/
 *                           /css/** → static/css/
 *                           /**     → static/
 *
 * - addInterceptors()     : 인터셉터 등록 및 경로 설정
 *                           AdminCheckInterceptor → /rentals, /notice/register
 *                           LoginCheckInterceptor → /member/**, /user_rentals 등
 *                           (로그인·회원가입·정적자원은 제외)
 *
 * ========== 참고 ==========
 * - @EnableWebMvc         : MVC 자동 설정 비활성화 → 정적 리소스 직접 등록 필수
 * - classpath:/static/    : src/main/resources/static/ 폴더를 가리킴
 * - excludePathPatterns() : addPathPatterns() 보다 우선 적용됨
 *   예) /member/** 에 인터셉터를 걸어도 /member/login 은 제외되어 통과
 */