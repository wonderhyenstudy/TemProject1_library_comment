package com.library.project.library.service;

import com.library.project.library.dto.MemberDTO;
import com.library.project.library.entity.Member;

/**
 * 회원 관련 비즈니스 로직을 정의하는 서비스 인터페이스
 *
 * 인터페이스로 선언하는 이유:
 *   - 컨트롤러가 구현체(MemberServiceImpl)에 직접 의존하지 않고
 *     인터페이스에 의존하게 하여 결합도를 낮춤 (DIP 원칙)
 *   - 구현체를 교체하거나 Mock 객체로 테스트할 때 유연하게 대응 가능
 *
 * 구현체: MemberServiceImpl
 * 사용 위치: MemberController (@RequiredArgsConstructor 로 자동 주입)
 *
 * 계층 구조:
 *   MemberController
 *       ↓ (인터페이스 의존)
 *   MemberService (이 파일)
 *       ↓ (구현)
 *   MemberServiceImpl
 *       ↓
 *   MemberRepository → DB
 */
public interface MemberService {

    /**
     * 회원가입 처리
     * MemberDTO를 받아 Member 엔티티로 변환 후 DB에 저장
     *
     * 사용 위치: MemberController.joinPost()
     *
     * @param memberDTO 회원가입 폼에서 입력받은 회원 정보
     * @return 생성된 회원의 DB PK(id)
     * @throws Exception 아이디 중복 등 DB 제약 조건 위반 시
     */
    Long register(MemberDTO memberDTO);

    /**
     * 로그인 아이디(mid)로 회원 한 명을 조회
     * Member 엔티티를 MemberDTO로 변환하여 반환
     *
     * 사용 위치:
     *   MemberController.loginPost()  → 로그인 시 비밀번호 비교
     *   MemberController.myPage()     → 마이페이지 최신 정보 조회
     *   MemberController.modifyGet()  → 수정 폼에 기존 정보 채우기
     *   MemberController.modifyPost() → 수정 후 세션 loginInfo 갱신
     *
     * @param mid 조회할 로그인 아이디
     * @return 해당 mid의 회원 정보 MemberDTO
     * @throws Exception 해당 mid의 회원이 없을 경우
     */
    MemberDTO readOne(String mid);

    /**
     * 회원 정보 수정 처리
     * MemberDTO의 변경 내용을 DB의 Member 엔티티에 반영
     * JPA dirty checking에 의해 트랜잭션 종료 시 UPDATE 쿼리 자동 실행
     *
     * 사용 위치: MemberController.modifyPost()
     *
     * @param memberDTO 수정할 회원 정보 (mname, email, region, mpw)
     */
    void modify(MemberDTO memberDTO);

    /**
     * 회원 탈퇴 처리
     * 해당 mid의 회원을 DB에서 삭제
     *
     * @param mid 탈퇴할 회원의 로그인 아이디
     */
    void remove(String mid);

    /**
     * 아이디 중복 여부 확인
     * 해당 mid가 이미 DB에 존재하는지 체크
     *
     * 사용 위치: MemberController.checkId() → 회원가입 폼 AJAX 중복 체크
     *
     * @param mid 중복 확인할 아이디
     * @return true: 이미 존재(사용 불가) / false: 사용 가능
     */
    boolean checkId(String mid);

    /**
     * 이메일 중복 여부 확인
     * 해당 email이 이미 DB에 등록되어 있는지 체크
     *
     * 사용 위치: MemberController.checkEmail() → 회원가입 폼 AJAX 중복 체크
     *
     * @param email 중복 확인할 이메일 주소
     * @return true: 이미 존재(사용 불가) / false: 사용 가능
     */
    boolean checkEmail(String email);

    // ── 아이디 / 비밀번호 찾기 [추가: 20260320] ──────────────────────────────

    /**
     * [1] 아이디 찾기
     * 이름(mname)과 이메일(email)이 모두 일치하는 회원의 아이디(mid)를 반환
     *
     * 사용 위치: MemberController.findIdPost()
     *
     * @param mname 입력한 이름
     * @param email 입력한 이메일
     * @return 찾은 아이디(mid) 문자열, 일치하는 회원 없으면 null
     */
    String findId(String mname, String email);

    /**
     * [2] 비밀번호 찾기 전 본인확인
     * 아이디(mid)와 이메일(email)이 모두 일치하는 회원이 존재하는지 확인
     * 일치 시 비밀번호 재설정 페이지 이동을 허용하는 용도로 사용
     *
     * 사용 위치: MemberController.findPwPost()
     *
     * @param mid   입력한 아이디
     * @param email 입력한 이메일
     * @return true: 본인확인 성공 / false: 정보 불일치
     */
    boolean checkMemberForPw(String mid, String email);

    /**
     * [3] 비밀번호 변경 처리 (암호화 없이 평문 저장)
     * 본인확인 완료 후 새 비밀번호로 DB를 업데이트
     *
     * 사용 위치:
     *   MemberController.resetPwPost()  → 비로그인 찾기 흐름 (find → reset-pw)
     *   MemberController.changePwPost() → 로그인 후 정보수정 흐름
     *
     * @param mid   비밀번호를 변경할 회원의 아이디
     * @param newPw 새 비밀번호 (현재 암호화 없이 평문 저장 → 추후 BCrypt 적용 권장)
     */
    void updatePassword(String mid, String newPw);
}

/*
 * ========== MemberService 변경 이력 ==========
 *
 * [최초 작성]
 * - register()     : 회원가입
 * - readOne()      : 아이디로 회원 조회
 * - modify()       : 회원 정보 수정
 * - remove()       : 회원 탈퇴
 * - checkId()      : 아이디 중복 체크
 * - checkEmail()   : 이메일 중복 체크
 *
 * [20260320 추가]
 * - findId()           : 이름+이메일로 아이디 찾기
 * - checkMemberForPw() : 아이디+이메일로 본인확인 (비밀번호 찾기 전)
 * - updatePassword()   : 비밀번호 변경 (암호화 없이 평문 저장)
 *
 * ========== MemberService 메서드 목록 ==========
 * - register()         : 회원가입 처리 → MemberController.joinPost()
 * - readOne()          : 아이디로 회원 조회 → loginPost / myPage / modifyGet / modifyPost
 * - modify()           : 회원 정보 수정 → MemberController.modifyPost()
 * - remove()           : 회원 탈퇴
 * - checkId()          : 아이디 중복 체크 → MemberController.checkId() (AJAX)
 * - checkEmail()       : 이메일 중복 체크 → MemberController.checkEmail() (AJAX)
 * - findId()           : 아이디 찾기 → MemberController.findIdPost()
 * - checkMemberForPw() : 비밀번호 찾기 본인확인 → MemberController.findPwPost()
 * - updatePassword()   : 비밀번호 변경 → resetPwPost() / changePwPost()
 *
 * ========== 참고 ==========
 * - 구현체: MemberServiceImpl
 * - updatePassword() 현재 평문 저장 → 실 서비스 적용 전 BCrypt 해시화 적용 권장
 */