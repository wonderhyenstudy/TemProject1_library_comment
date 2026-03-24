package com.library.project.library.controller;

import com.library.project.library.dto.InquiryListReplyCountDTO;
import com.library.project.library.dto.MemberDTO;
import com.library.project.library.dto.PageRequestDTO;
import com.library.project.library.dto.PageResponseDTO;
import com.library.project.library.service.InquiryService;
import com.library.project.library.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/**
 * 회원 관련 요청을 처리하는 컨트롤러
 *
 * 담당 기능: 회원가입, 로그인, 로그아웃, 마이페이지, 정보수정,
 *           아이디/이메일 중복체크, 아이디·비밀번호 찾기, 내 문의내역
 *
 * 공통 URL prefix: /member (클래스 레벨 @RequestMapping)
 * 뷰 경로: src/main/resources/templates/member/
 */
@Controller           // Spring MVC 컨트롤러 선언 → 뷰(HTML)를 반환하는 컨트롤러
@RequestMapping("/member") // 이 클래스의 모든 메서드 URL 앞에 /member 가 자동으로 붙음
@Log4j2               // Lombok: log 변수 자동 생성 (Log4j2 기반)
@RequiredArgsConstructor // Lombok: final 필드를 파라미터로 받는 생성자 자동 생성 (의존성 주입)
@Tag(name = "Member Controller", description = "회원 관련 화면 및 로그인/로그아웃 처리") // Swagger 문서 태그
public class MemberController {

    private final MemberService memberService;   // 회원 비즈니스 로직 서비스
    private final InquiryService inquiryService; // 문의 비즈니스 로직 서비스

    // =====================================================================
    // 1. 회원가입 화면 (GET) - /member/join
    // =====================================================================

    /**
     * 회원가입 화면을 반환하는 메서드
     * 반환 타입이 void이므로 요청 URL과 동일한 뷰를 자동으로 찾음
     * → templates/member/join.html 렌더링
     */
    @GetMapping("/join")
    public void joinGet() {
        log.info("MemberController - joinGet() 진입 (join.html 호출)");
    }

    // =====================================================================
    // 2. 회원가입 처리 (POST) - /member/join
    // =====================================================================

    /**
     * 회원가입 폼 데이터를 받아 처리하는 메서드
     *
     * @param memberDTO        폼에서 입력받은 회원 정보 (@Valid: Bean Validation 자동 실행)
     * @param bindingResult    유효성 검사 결과 (에러 정보 포함)
     * @param redirectAttributes redirect 시 데이터를 일회성으로 전달하는 객체 (FlashAttribute)
     * @return 성공 시 /member/login, 실패 시 /member/join 으로 redirect
     */
    @Operation(summary = "회원가입 처리 (POST)", description = "회원가입 처리 (POST)") // Swagger 문서
    @PostMapping("/join")
    public String joinPost(@Valid MemberDTO memberDTO,
                           BindingResult bindingResult,
                           RedirectAttributes redirectAttributes) {

        log.info("MemberController - joinPost() 처리 중: " + memberDTO);

        // 유효성 검사 실패 시 (예: 필수 입력값 누락, 형식 오류 등)
        // bindingResult는 반드시 @Valid 바로 다음 파라미터에 위치해야 함
        if (bindingResult.hasErrors()) {
            log.info("유효성 검사 에러 발생");
            redirectAttributes.addFlashAttribute("errors", bindingResult.getAllErrors()); // 에러 목록 전달
            return "redirect:/member/join"; // 회원가입 페이지로 되돌아감
        }

        try {
            memberService.register(memberDTO); // DB에 회원 저장
        } catch (Exception e) {
            // 아이디 중복 등 DB 제약 조건 위반 시 예외 발생
            log.error("중복 아이디 에러: " + e.getMessage());
            redirectAttributes.addFlashAttribute("error", "mid"); // 뷰에서 "mid" 에러로 분기
            return "redirect:/member/join";
        }

        redirectAttributes.addFlashAttribute("result", "success"); // 가입 성공 메시지 전달
        return "redirect:/member/login"; // 로그인 페이지로 이동
    }

    // =====================================================================
    // 3. 로그인 화면 (GET) - /member/login
    // =====================================================================

    /**
     * 로그인 화면을 반환하는 메서드
     *
     * 추가 기능:
     *   1) 쿠키에서 savedMid를 읽어 아이디 저장 기능 구현
     *   2) URL 파라미터로 dest가 넘어오면 세션에 저장 (로그인 후 원래 목적지로 이동)
     *
     * @param savedMid  쿠키에서 읽어온 저장된 아이디 (없으면 빈 문자열)
     * @param dest      로그인 후 이동할 목적지 URL (URL 파라미터로 전달, 선택값)
     * @param session   dest를 저장할 세션
     * @param model     뷰에 데이터 전달
     * @return templates/member/login.html
     */
    @GetMapping("/login")
    public String loginGet(
            @CookieValue(value = "savedMid", defaultValue = "") String savedMid, // 쿠키에서 아이디 읽기
            @RequestParam(value = "dest", required = false) String dest,         // URL 파라미터로 목적지 수신
            HttpSession session,
            Model model) {

        // URL 파라미터로 dest가 넘어올 때 세션에 저장
        // 예) /member/login?dest=/book/list → 로그인 성공 후 /book/list 로 이동
        if (dest != null && !dest.isEmpty()) {
            session.setAttribute("dest", dest);
        }

        log.info("MemberController - loginGet() 진입");
        model.addAttribute("savedMid", savedMid); // 뷰에서 아이디 입력란 자동 채우기용
        return "member/login";
    }

    // =====================================================================
    // 4. 로그인 처리 (POST) - /member/login
    // =====================================================================

    /**
     * 로그인 폼 데이터를 받아 인증을 처리하는 메서드
     *
     * 처리 흐름:
     *   1) 아이디로 회원 조회 → 없으면 "id" 에러
     *   2) 비밀번호 일치 확인 → 불일치 시 "password" 에러
     *   3) 로그인 성공 → 세션에 loginInfo 저장
     *   4) rememberMe 체크 여부에 따라 savedMid 쿠키 설정/삭제
     *   5) dest(목적지)가 세션에 있으면 해당 페이지로, 없으면 마이페이지로 이동
     *
     * @param mid              입력한 아이디
     * @param mpw              입력한 비밀번호
     * @param rememberMe       아이디 저장 체크박스 여부 (기본값 false)
     * @param session          로그인 정보(loginInfo)를 저장할 세션
     * @param response         쿠키를 응답에 추가하기 위한 객체
     * @param redirectAttributes redirect 시 에러 메시지 전달용
     * @return 로그인 성공 시 dest 또는 /member/mypage, 실패 시 /member/login
     */
    @Operation(summary = "로그인 처리 (POST)", description = "로그인 처리 (POST)")
    @PostMapping("/login")
    public String loginPost(String mid, String mpw,
                            @RequestParam(defaultValue = "false") boolean rememberMe,
                            HttpSession session,
                            HttpServletResponse response,
                            RedirectAttributes redirectAttributes) {
        try {
            MemberDTO memberDTO = memberService.readOne(mid); // 아이디로 회원 조회

            // 비밀번호 일치 확인
            if (memberDTO.getMpw().equals(mpw)) {
                session.setAttribute("loginInfo", memberDTO); // 세션에 로그인 정보 저장
                log.info("로그인 성공! 세션 저장 완료.");

                // 아이디 저장 처리 (rememberMe 쿠키)
                if (rememberMe) {
                    // 체크 시: savedMid 쿠키 생성 (30일 유지)
                    Cookie cookie = new Cookie("savedMid", mid);
                    cookie.setMaxAge(60 * 60 * 24 * 30); // 30일 (초 단위)
                    cookie.setPath("/");       // 모든 경로에서 쿠키 전송
                    cookie.setHttpOnly(true);  // JS에서 접근 불가 (XSS 방지)
                    response.addCookie(cookie);
                } else {
                    // 미체크 시: savedMid 쿠키 즉시 삭제 (maxAge=0)
                    Cookie cookie = new Cookie("savedMid", null);
                    cookie.setMaxAge(0);
                    cookie.setPath("/");
                    response.addCookie(cookie);
                }

                // dest(원래 가려던 목적지) 처리
                // LoginCheckInterceptor 또는 loginGet()에서 세션에 저장해둔 값
                String dest = (String) session.getAttribute("dest");
                session.removeAttribute("dest"); // 사용 후 세션에서 제거 (1회성)

                if (dest != null) {
                    log.info("이전 목적지로 이동: " + dest);
                    return "redirect:" + dest; // 원래 가려던 페이지로 이동
                }
                return "redirect:/member/mypage"; // 목적지 없으면 마이페이지로

            } else {
                // 비밀번호 불일치
                redirectAttributes.addFlashAttribute("error", "password");
                return "redirect:/member/login";
            }

        } catch (Exception e) {
            // 아이디 존재하지 않음 (readOne에서 예외 발생)
            redirectAttributes.addFlashAttribute("error", "id");
            return "redirect:/member/login";
        }
    }

    // =====================================================================
    // 5. 로그아웃 (GET) - /member/logout
    // =====================================================================

    /**
     * 로그아웃을 처리하는 메서드
     *
     * 처리 순서:
     *   1) 서버 세션 무효화 (session.invalidate())
     *   2) 브라우저의 JSESSIONID 쿠키 직접 삭제 (maxAge=0)
     *   3) 로그인 페이지로 redirect
     *
     * 세션 무효화만으로는 브라우저에 쿠키가 남아 있을 수 있으므로
     * 쿠키도 명시적으로 삭제하여 완전한 로그아웃을 보장함
     *
     * @param session          무효화할 세션
     * @param response         쿠키 삭제 응답을 보낼 객체
     * @param redirectAttributes 로그아웃 성공 메시지 전달용
     * @return redirect:/member/login
     */
    @GetMapping("/logout")
    public String logout(HttpSession session, HttpServletResponse response, RedirectAttributes redirectAttributes) {
        log.info("MemberController - logout() 실행. 로그아웃 되었습니다.");

        // 1. 서버 세션 무효화
        // session에 저장된 loginInfo 등 모든 속성이 삭제되고 세션이 종료됨
        if (session != null) {
            session.invalidate();
        }

        // 2. 브라우저 JSESSIONID 쿠키 직접 삭제
        // maxAge=0 으로 설정하면 브라우저가 즉시 해당 쿠키를 삭제함
        // path는 세션 생성 시 설정과 동일하게 "/" 로 맞춰야 정상 삭제됨
        Cookie cookie = new Cookie("JSESSIONID", null);
        cookie.setMaxAge(0);      // 즉시 만료
        cookie.setPath("/");      // 전체 경로에 적용
        cookie.setHttpOnly(true); // JS 접근 차단
        response.addCookie(cookie);

        redirectAttributes.addFlashAttribute("logout", "success"); // 로그아웃 성공 메시지
        return "redirect:/member/login";
    }

    // =====================================================================
    // 6. 마이페이지 (GET) - /member/mypage
    // =====================================================================

    /**
     * 마이페이지 화면을 반환하는 메서드
     *
     * 인터셉터(LoginCheckInterceptor)가 먼저 loginInfo를 체크하므로
     * 이 메서드에 진입했을 때는 loginInfo가 반드시 세션에 존재함.
     * 그러나 만약을 대비해 null 체크를 한 번 더 수행함.
     *
     * 동작 흐름:
     *   요청 → LoginCheckInterceptor (loginInfo 체크) → 통과 시 → myPage() 실행
     *
     * @param session 세션에서 loginInfo를 꺼내 mid를 추출
     * @param model   조회한 회원 정보를 뷰에 전달
     * @return templates/member/mypage.html
     */
    @Operation(summary = "마이페이지 (GET)", description = "마이페이지 (GET)")
    @GetMapping("/mypage")
    public String myPage(HttpSession session, Model model) {
        log.info("MemberController - 마이페이지 진입 되었습니다.");

        MemberDTO loginInfo = (MemberDTO) session.getAttribute("loginInfo");

        // 인터셉터에서 이미 체크하지만, 이중 안전장치
        if (loginInfo == null) {
            return "redirect:/member/login";
        }

        String mid = loginInfo.getMid();
        MemberDTO memberDTO = memberService.readOne(mid); // DB에서 최신 회원 정보 조회
        model.addAttribute("dto", memberDTO);             // 뷰에 회원 정보 전달
        return "member/mypage";
    }

    // =====================================================================
    // 7. 정보 수정 화면 (GET) - /member/modify
    // =====================================================================

    /**
     * 정보 수정 화면을 반환하는 메서드
     *
     * 세션에서 현재 로그인한 회원의 mid를 꺼내
     * DB에서 최신 정보를 조회한 뒤 수정 폼에 채워줌
     *
     * @param session 로그인한 회원의 mid 추출용
     * @param model   조회한 회원 정보를 뷰에 전달
     * @return templates/member/modify.html
     */
    @GetMapping("/modify")
    public String modifyGet(HttpSession session, Model model) {
        MemberDTO loginInfo = (MemberDTO) session.getAttribute("loginInfo");
        String mid = loginInfo.getMid();
        log.info("MemberController - modifyGet() 호출: " + mid);

        MemberDTO memberDTO = memberService.readOne(mid); // DB에서 현재 회원 정보 조회
        model.addAttribute("dto", memberDTO);             // 수정 폼에 기존 데이터 채우기
        return "member/modify";
    }

    // =====================================================================
    // 8. 정보 수정 처리 (POST) - /member/modify
    // =====================================================================

    /**
     * 정보 수정 폼 데이터를 받아 처리하는 메서드
     *
     * 중요: 수정 완료 후 세션의 loginInfo도 최신 정보로 갱신해야 함
     * → 갱신하지 않으면 마이페이지 redirect 시 loginInfo가 이전 값이라
     *   null 체크 또는 이름 표시 등에서 오류가 발생할 수 있음
     *
     * @param memberDTO        수정 폼에서 받은 회원 정보
     * @param bindingResult    유효성 검사 결과
     * @param session          세션 loginInfo 갱신용
     * @param redirectAttributes redirect 시 결과 메시지 전달용
     * @return 성공 시 /member/mypage, 실패 시 /member/modify 로 redirect
     */
    @Operation(summary = "회원 정보 수정 처리 (POST)", description = "회원 정보 수정 처리 (POST)")
    @PostMapping("/modify")
    public String modifyPost(@Valid MemberDTO memberDTO,
                             BindingResult bindingResult,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {

        log.info("MemberController - modifyPost() 진행: " + memberDTO);

        // 유효성 검사 실패 시
        if (bindingResult.hasErrors()) {
            log.info("수정 유효성 에러 상세내용: " + bindingResult.getAllErrors());
            redirectAttributes.addFlashAttribute("errors", bindingResult.getAllErrors());
            redirectAttributes.addAttribute("mid", memberDTO.getMid());
            return "redirect:/member/modify";
        }

        try {
            memberService.modify(memberDTO); // DB 회원 정보 수정

            // 수정 후 세션 loginInfo를 최신 정보로 갱신
            // 이 작업을 하지 않으면 세션의 loginInfo가 수정 이전 정보를 유지하게 됨
            MemberDTO updatedMember = memberService.readOne(memberDTO.getMid());
            session.setAttribute("loginInfo", updatedMember);
            log.info("세션 loginInfo 갱신 완료: " + updatedMember.getMid());

        } catch (Exception e) {
            log.error("수정 실패: " + e.getMessage());
            return "redirect:/member/modify";
        }

        redirectAttributes.addFlashAttribute("result", "modified"); // 수정 성공 메시지
        return "redirect:/member/mypage";
    }

    // =====================================================================
    // 9. 아이디 중복 체크 (AJAX) - GET /member/checkId
    // =====================================================================

    /**
     * 아이디 중복 여부를 확인하여 문자열로 반환하는 메서드 (AJAX 전용)
     *
     * @ResponseBody: 반환값을 뷰로 처리하지 않고 HTTP 응답 본문에 직접 씀
     * 회원가입 폼에서 아이디 입력 시 실시간으로 중복 체크에 사용
     *
     * @param mid 중복 체크할 아이디
     * @return "exist" (중복) 또는 "ok" (사용 가능)
     */
    @Operation(summary = "아이디 중복 체크 (GET)", description = "아이디 중복 체크 (GET)")
    @GetMapping("/checkId")
    @ResponseBody // 반환 문자열을 JSON/텍스트로 직접 응답 (뷰 렌더링 없음)
    public String checkId(String mid) {
        boolean exists = memberService.checkId(mid);
        return exists ? "exist" : "ok";
    }

    // =====================================================================
    // 10. 이메일 중복 체크 (AJAX) - GET /member/checkEmail
    // =====================================================================

    /**
     * 이메일 중복 여부를 확인하여 문자열로 반환하는 메서드 (AJAX 전용)
     *
     * @param email 중복 체크할 이메일
     * @return "exist" (중복) 또는 "ok" (사용 가능)
     */
    @GetMapping("/checkEmail")
    @ResponseBody
    public String checkEmail(String email) {
        return memberService.checkEmail(email) ? "exist" : "ok";
    }

    // =====================================================================
    // 11. 아이디/비밀번호 찾기 페이지 (GET) - /member/find
    // =====================================================================

    /**
     * 아이디·비밀번호 찾기 페이지를 반환하는 메서드
     *
     * @return templates/member/find.html
     */
    @GetMapping("/find")
    public String findGet(Model model) {
        log.info("아이디 찾기 페이지 (GET)");
        return "member/find";
    }

    // =====================================================================
    // 12. 아이디 찾기 처리 (POST) - /member/find-id
    // =====================================================================

    /**
     * 이름과 이메일로 아이디를 찾아 결과를 찾기 페이지에 전달하는 메서드
     *
     * @param mname              입력한 이름
     * @param email              입력한 이메일
     * @param redirectAttributes 찾은 아이디 또는 에러 메시지 전달용
     * @return redirect:/member/find (결과를 FlashAttribute로 전달)
     */
    @PostMapping("/find-id")
    public String findIdPost(String mname, String email, RedirectAttributes redirectAttributes) {
        log.info("아이디 찾기 처리 (POST)" + mname);

        String mid = memberService.findId(mname, email); // 이름+이메일로 아이디 조회
        if (mid != null) {
            redirectAttributes.addFlashAttribute("foundMid", mid);     // 찾은 아이디 전달
        } else {
            redirectAttributes.addFlashAttribute("errorId", "fail");   // 조회 실패 메시지
        }
        return "redirect:/member/find";
    }

    // =====================================================================
    // 13. 비밀번호 찾기 페이지 (GET) - /member/find-pw-page
    // =====================================================================

    /**
     * 비밀번호 찾기(본인확인) 페이지를 반환하는 메서드
     *
     * @return templates/member/find-pw.html
     */
    @GetMapping("/find-pw-page")
    public String findPwPageGet(Model model) {
        log.info("비밀번호 찾기 페이지 (GET)");
        return "member/find-pw";
    }

    // =====================================================================
    // 14. 비밀번호 찾기 본인확인 처리 (POST) - /member/find-pw
    // =====================================================================

    /**
     * 아이디와 이메일로 본인 확인 후 비밀번호 재설정 페이지로 이동하는 메서드
     *
     * 인증 성공 시: verifiedMid를 FlashAttribute로 전달 → reset-pw 페이지에서 사용
     * 인증 실패 시: errorPw 메시지 전달 → 찾기 페이지로 되돌아감
     *
     * @param mid                본인확인용 아이디
     * @param email              본인확인용 이메일
     * @param redirectAttributes 인증 결과 메시지 전달용
     * @return 성공: redirect:/member/reset-pw / 실패: redirect:/member/find-pw-page
     */
    @PostMapping("/find-pw")
    public String findPwPost(String mid, String email, RedirectAttributes redirectAttributes) {
        log.info("비밀번호 찾기 시도: mid=" + mid + ", email=" + email);

        if (memberService.checkMemberForPw(mid, email)) {
            // 본인 확인 성공 → 재설정 페이지로 mid 전달
            redirectAttributes.addFlashAttribute("verifiedMid", mid);
            return "redirect:/member/reset-pw";
        }

        // 본인 확인 실패
        log.warn("비밀번호 찾기 실패: 정보 불일치");
        redirectAttributes.addFlashAttribute("errorPw", "fail");
        return "redirect:/member/find-pw-page";
    }

    // =====================================================================
    // 15. 비밀번호 재설정 화면 (GET) - /member/reset-pw
    // =====================================================================

    /**
     * 비밀번호 재설정 입력 화면을 반환하는 메서드
     * findPwPost()에서 verifiedMid가 FlashAttribute로 전달되어 있음
     *
     * @return templates/member/reset-pw.html
     */
    @GetMapping("/reset-pw")
    public String resetPwGet(Model model) {
        log.info("비밀번호 재설정 화면 (GET)");
        return "member/reset-pw";
    }

    // =====================================================================
    // 16. 비밀번호 재설정 처리 (POST) - /member/reset-pw
    // =====================================================================

    /**
     * 비밀번호 재설정 폼 데이터를 받아 실제로 변경하는 메서드
     * 비로그인 상태에서 찾기 흐름(find → find-pw → reset-pw)으로 사용
     *
     * @param mid                변경할 회원의 아이디
     * @param newPw              새 비밀번호
     * @param redirectAttributes 변경 성공 메시지 전달용
     * @return redirect:/member/login
     */
    @PostMapping("/reset-pw")
    public String resetPwPost(String mid, String newPw, RedirectAttributes redirectAttributes) {
        log.info("비밀번호 재설정 처리 시작: mid=" + mid);
        memberService.updatePassword(mid, newPw); // DB 비밀번호 변경
        redirectAttributes.addFlashAttribute("result", "pwChanged");
        return "redirect:/member/login";
    }

    // =====================================================================
    // 17. 비밀번호 변경 처리 (POST) - /member/change-pw
    // =====================================================================

    /**
     * 로그인 후 정보수정 화면에서 비밀번호를 변경하는 메서드
     * reset-pw(비로그인 찾기 흐름)와 달리 로그인 상태에서 사용하는 변경 엔드포인트
     *
     * @param mid                변경할 회원의 아이디
     * @param newPw              새 비밀번호
     * @param redirectAttributes 변경 성공 메시지 전달용
     * @return redirect:/member/login
     */
    @PostMapping("/change-pw")
    public String changePwPost(String mid, String newPw, RedirectAttributes redirectAttributes) {
        log.info("비밀번호 변경 처리 시작: mid=" + mid);
        memberService.updatePassword(mid, newPw);
        redirectAttributes.addFlashAttribute("result", "pwChanged");
        return "redirect:/member/login";
    }

    // =====================================================================
    // 18. 내 문의 내역 (GET) - /member/inquiryList
    // =====================================================================

    /**
     * 현재 로그인한 회원의 문의 내역 목록을 조회하는 메서드
     *
     * Principal: Spring Security가 관리하는 인증 객체로, 현재 로그인한 사용자 정보를 담고 있음
     * principal.getName()으로 로그인 아이디(writer)를 꺼냄
     * principal이 null이면 테스트용 "user1"을 기본값으로 사용
     *
     * @param pageRequestDTO 페이지 번호, 크기 등 페이징 정보
     * @param model          조회 결과와 작성자 정보를 뷰에 전달
     * @param principal      현재 로그인한 사용자 정보 (Spring Security 인증 객체)
     * @return templates/inquiry/myList.html
     */
    @GetMapping("/inquiryList")
    public String myList(PageRequestDTO pageRequestDTO, Model model, Principal principal) {
        log.info(">>>> 내 문의 내역 페이지 접속 중...");

        // 로그인 사용자 아이디 추출 (principal이 null이면 테스트용 기본값 사용)
        String writer = "user1";
        if (principal != null) {
            writer = principal.getName(); // Spring Security 인증 객체에서 아이디 추출
        }

        // 작성자(writer) 기준으로 내 문의 목록 페이징 조회
        PageResponseDTO<InquiryListReplyCountDTO> responseDTO =
                inquiryService.getMyInquiryList(writer, pageRequestDTO);

        model.addAttribute("responseDTO", responseDTO); // 문의 목록 + 페이징 정보
        model.addAttribute("writer", writer);           // 작성자 이름 (화면 표시용)

        return "inquiry/myList"; // templates/inquiry/myList.html
    }
}

/*
 * ========== MemberController 변경 이력 ==========
 *
 * [20260323 수정 내용]
 * 1. logout()
 *    - session.invalidate() 로 서버 세션 무효화
 *    - Cookie maxAge=0 으로 브라우저 JSESSIONID 쿠키 직접 삭제
 *
 * 2. myPage()
 *    - void → String 반환으로 변경
 *    - 세션 loginInfo 검증 추가 (없으면 로그인 페이지로 redirect)
 *
 * 3. modifyPost()
 *    - HttpSession 파라미터 추가
 *    - DB 수정 완료 후 세션 loginInfo 최신 정보로 갱신
 *    - (갱신 안 하면 수정 후 마이페이지 redirect 시 loginInfo null로 튕김)
 *
 * 4. loginPost()
 *    - rememberMe(아이디 저장) 쿠키 기능 추가
 *    - dest 기능 유지 (인터셉터에서 저장한 이전 목적지로 로그인 후 이동)
 *
 * ========== MemberController 메서드 목록 ==========
 * - joinGet()         : GET  /member/join          → 회원가입 화면
 * - joinPost()        : POST /member/join          → 회원가입 처리
 * - loginGet()        : GET  /member/login         → 로그인 화면 (아이디 저장 쿠키 + dest 처리)
 * - loginPost()       : POST /member/login         → 로그인 처리 (세션 저장 + rememberMe 쿠키 + dest 이동)
 * - logout()          : GET  /member/logout        → 로그아웃 (세션 무효화 + JSESSIONID 쿠키 삭제)
 * - myPage()          : GET  /member/mypage        → 마이페이지 (세션 검증)
 * - modifyGet()       : GET  /member/modify        → 정보 수정 화면
 * - modifyPost()      : POST /member/modify        → 정보 수정 처리 (세션 loginInfo 갱신)
 * - checkId()         : GET  /member/checkId       → 아이디 중복 체크 (AJAX)
 * - checkEmail()      : GET  /member/checkEmail    → 이메일 중복 체크 (AJAX)
 * - findGet()         : GET  /member/find          → 아이디/비밀번호 찾기 페이지
 * - findIdPost()      : POST /member/find-id       → 아이디 찾기 처리
 * - findPwPageGet()   : GET  /member/find-pw-page  → 비밀번호 찾기 본인확인 페이지
 * - findPwPost()      : POST /member/find-pw       → 비밀번호 찾기 본인확인 처리
 * - resetPwGet()      : GET  /member/reset-pw      → 비밀번호 재설정 화면
 * - resetPwPost()     : POST /member/reset-pw      → 비밀번호 재설정 처리 (비로그인 찾기 흐름)
 * - changePwPost()    : POST /member/change-pw     → 비밀번호 변경 처리 (로그인 후 정보수정 흐름)
 * - myList()          : GET  /member/inquiryList   → 내 문의 내역 목록
 */