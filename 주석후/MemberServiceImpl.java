package com.library.project.library.service;

import com.library.project.library.dto.MemberDTO;
import com.library.project.library.entity.Member;
import com.library.project.library.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * MemberService 인터페이스의 구현체
 *
 * 회원 가입, 조회, 수정, 삭제, 중복체크, 아이디/비밀번호 찾기 등
 * 회원 관련 모든 비즈니스 로직을 처리한다.
 *
 * @Transactional: 클래스 레벨에 선언하여 모든 메서드에 트랜잭션을 적용
 *   → 메서드 실행 중 예외 발생 시 자동 롤백되어 데이터 일관성 보장
 *   → JPA dirty checking(변경 감지)도 트랜잭션 안에서만 동작하므로 필수
 *
 * 사용 위치: MemberController (@RequiredArgsConstructor 로 자동 주입)
 *
 * 계층 구조:
 *   MemberController
 *       ↓
 *   MemberServiceImpl (이 파일)
 *       ↓
 *   MemberRepository → DB
 */
@Service             // Spring 빈으로 등록 → 컨트롤러에서 @RequiredArgsConstructor 로 주입됨
@Log4j2              // Lombok: log 변수 자동 생성 (Log4j2 기반)
@RequiredArgsConstructor // Lombok: final 필드를 파라미터로 받는 생성자 자동 생성 (의존성 주입)
@Transactional       // 모든 메서드에 트랜잭션 적용 (데이터 일관성 + dirty checking 보장)
public class MemberServiceImpl implements MemberService {

    private final MemberRepository memberRepository; // 회원 DB 접근 리포지토리
    private final ModelMapper modelMapper;           // Entity ↔ DTO 자동 변환 라이브러리

    // =====================================================================
    // 1. 회원가입
    // =====================================================================

    /**
     * 회원가입 처리 메서드
     *
     * 처리 흐름:
     *   MemberDTO → ModelMapper → Member(Entity) → DB 저장 → 생성된 id 반환
     *
     * 주의: DTO의 role 필드가 null이면 DB에 null로 저장될 수 있음
     *       → 회원가입 폼에서 role을 "USER"로 기본값 설정하거나
     *          여기서 member.setRole(Member.Role.USER) 등으로 수동 세팅 필요
     *
     * @param memberDTO 회원가입 폼에서 전달받은 회원 정보
     * @return 생성된 회원의 DB PK(id)
     */
    @Override
    public Long register(MemberDTO memberDTO) {
        log.info("MemberServiceImpl - register: " + memberDTO);

        // ModelMapper: MemberDTO의 각 필드를 Member 엔티티의 동일 이름 필드에 자동 매핑
        Member member = modelMapper.map(memberDTO, Member.class);

        // DB에 저장 후 생성된 PK(id) 반환
        // save()는 INSERT 후 저장된 엔티티를 반환하므로 .getId()로 PK 추출
        return memberRepository.save(member).getId();
    }

    // =====================================================================
    // 2. 회원 단건 조회 (아이디로 조회)
    // =====================================================================

    /**
     * 로그인 아이디(mid)로 회원 한 명을 조회하여 DTO로 반환하는 메서드
     *
     * 처리 흐름:
     *   mid → DB 조회 → Member(Entity) → ModelMapper → MemberDTO → role 수동 세팅 → 반환
     *
     * role 수동 세팅 이유:
     *   Member 엔티티의 role은 enum(Role.USER/ADMIN) 타입이고
     *   MemberDTO의 role은 String 타입이라 ModelMapper가 자동 변환을 못 함
     *   → member.getRole().name() 으로 enum을 "USER"/"ADMIN" 문자열로 직접 변환
     *
     * 사용 위치:
     *   MemberController.loginPost()  → 로그인 시 비밀번호 비교
     *   MemberController.myPage()     → 마이페이지 최신 정보 표시
     *   MemberController.modifyGet()  → 수정 폼에 기존 정보 채우기
     *   MemberController.modifyPost() → 수정 후 세션 loginInfo 갱신
     *
     * @param mid 조회할 로그인 아이디
     * @return 해당 회원 정보가 담긴 MemberDTO
     * @throws java.util.NoSuchElementException 해당 mid의 회원이 없을 경우
     */
    @Override
    public MemberDTO readOne(String mid) {
        log.info("MemberServiceImpl - readOne: " + mid);

        Optional<Member> result = memberRepository.findByMid(mid);
        Member member = result.orElseThrow(); // 조회 결과 없으면 NoSuchElementException 발생

        // ModelMapper로 Entity → DTO 자동 변환
        MemberDTO memberDTO = modelMapper.map(member, MemberDTO.class);

        // role: enum → String 수동 변환 (ModelMapper가 자동 처리 못 함)
        // member.getRole().name() : Member.Role.USER → "USER" 문자열로 변환
        memberDTO.setRole(member.getRole().name());

        return memberDTO;
    }

    // =====================================================================
    // 3. 회원 정보 수정
    // =====================================================================

    /**
     * 회원 정보를 수정하는 메서드
     *
     * 처리 흐름:
     *   mid로 DB에서 회원 조회 → change() 메서드로 필드 값 변경
     *   → @Transactional + JPA dirty checking → 트랜잭션 종료 시 UPDATE 자동 실행
     *
     * dirty checking(변경 감지):
     *   JPA는 트랜잭션 안에서 조회한 엔티티의 변경사항을 추적함
     *   → 트랜잭션 종료 시 변경된 필드만 UPDATE 쿼리로 자동 반영
     *   → save()를 명시적으로 호출하지 않아도 되지만 여기서는 명시적으로 호출함
     *
     * 사용 위치: MemberController.modifyPost()
     *
     * @param memberDTO 수정할 정보가 담긴 DTO (mname, email, region, mpw 사용)
     */
    @Override
    public void modify(MemberDTO memberDTO) {
        log.info("MemberServiceImpl - modify: " + memberDTO);

        Optional<Member> result = memberRepository.findByMid(memberDTO.getMid());
        Member member = result.orElseThrow(); // 해당 회원 없으면 예외 발생

        // Member 엔티티의 change() 도메인 메서드로 필드 값 변경
        // setter 대신 의미 있는 메서드를 통해 상태를 변경하는 도메인 주도 설계 방식
        member.change(memberDTO.getMname(), memberDTO.getEmail(), memberDTO.getRegion(), memberDTO.getMpw());

        memberRepository.save(member); // 명시적 save로 UPDATE 실행
    }

    // =====================================================================
    // 4. 회원 탈퇴
    // =====================================================================

    /**
     * 회원을 DB에서 삭제하는 메서드
     *
     * mid로 회원을 먼저 조회한 뒤 PK(id)로 삭제
     * mid를 직접 deleteByMid()로 삭제하지 않고 findByMid() → deleteById() 순으로
     * 처리하는 이유: 존재하지 않는 mid에 대한 삭제 시도를 사전에 차단
     *
     * @param mid 탈퇴할 회원의 로그인 아이디
     */
    @Override
    public void remove(String mid) {
        log.info("MemberServiceImpl - remove: " + mid);

        Optional<Member> result = memberRepository.findByMid(mid);
        Member member = result.orElseThrow(); // 해당 회원 없으면 예외 발생

        memberRepository.deleteById(member.getId()); // PK로 삭제
    }

    // =====================================================================
    // 5. 아이디 중복 체크
    // =====================================================================

    /**
     * 아이디 중복 여부를 확인하는 메서드
     *
     * MemberRepository.existsByMid() → DB에 해당 mid 존재 여부를 COUNT로 확인
     *
     * 사용 위치: MemberController.checkId() → 회원가입 폼 AJAX 실시간 중복 체크
     *
     * @param mid 중복 확인할 아이디
     * @return true: 이미 존재하는 아이디 / false: 사용 가능한 아이디
     */
    @Override
    public boolean checkId(String mid) {
        boolean result = memberRepository.existsByMid(mid);
        log.info("DB 조회 결과 (있으면 true): " + result);
        return result;
    }

    // =====================================================================
    // 6. 이메일 중복 체크
    // =====================================================================

    /**
     * 이메일 중복 여부를 확인하는 메서드
     *
     * MemberRepository.existsByEmail() → DB에 해당 email 존재 여부를 COUNT로 확인
     *
     * 사용 위치: MemberController.checkEmail() → 회원가입 폼 AJAX 실시간 중복 체크
     *
     * @param email 중복 확인할 이메일 주소
     * @return true: 이미 등록된 이메일 / false: 사용 가능한 이메일
     */
    @Override
    public boolean checkEmail(String email) {
        return memberRepository.existsByEmail(email);
    }

    // =====================================================================
    // 7. 아이디 찾기 [추가: 20260320]
    // =====================================================================

    /**
     * 이름과 이메일이 일치하는 회원의 아이디(mid)를 반환하는 메서드
     *
     * 처리 흐름:
     *   이름+이메일 → DB 조회 → 일치하는 회원의 mid 반환 (없으면 null)
     *
     * .map(Member::getMid) : Optional<Member> → Optional<String>(mid) 로 변환
     * .orElse(null)        : 조회 결과 없으면 null 반환
     *
     * 사용 위치: MemberController.findIdPost()
     *   → null이 아니면 foundMid FlashAttribute로 화면에 아이디 표시
     *   → null이면 errorId "fail" 메시지 표시
     *
     * @param mname 입력한 이름
     * @param email 입력한 이메일
     * @return 찾은 아이디(mid), 일치하는 회원 없으면 null
     */
    @Override
    public String findId(String mname, String email) {
        log.info("서비스로 넘어온 값: " + mname + ", " + email);

        return memberRepository.findByMnameAndEmail(mname, email)
                .map(Member::getMid) // Optional<Member> → Optional<String>(mid) 변환
                .orElse(null);       // 없으면 null 반환
    }

    // =====================================================================
    // 8. 비밀번호 찾기 전 본인확인 [추가: 20260320]
    // =====================================================================

    /**
     * 아이디와 이메일이 모두 일치하는 회원이 존재하는지 확인하는 메서드
     *
     * .isPresent() : Optional에 값이 있으면 true, 없으면 false 반환
     * → 실제 엔티티를 꺼낼 필요 없이 존재 여부만 확인하므로 isPresent() 사용
     *
     * 사용 위치: MemberController.findPwPost()
     *   → true이면 verifiedMid 전달 후 reset-pw 페이지로 이동 허용
     *   → false이면 errorPw "fail" 메시지 표시
     *
     * @param mid   입력한 아이디
     * @param email 입력한 이메일
     * @return true: 본인확인 성공 / false: 정보 불일치
     */
    @Override
    public boolean checkMemberForPw(String mid, String email) {
        return memberRepository.findByMidAndEmail(mid, email).isPresent();
    }

    // =====================================================================
    // 9. 비밀번호 변경 [추가: 20260320]
    // =====================================================================

    /**
     * 회원의 비밀번호를 새 비밀번호로 변경하는 메서드
     *
     * 처리 흐름:
     *   mid → DB 조회 → change() 메서드로 비밀번호만 변경
     *   → @Transactional + dirty checking → UPDATE 자동 실행
     *
     * change() 호출 시 이름/이메일/지역은 기존 값 그대로 유지하고
     * 비밀번호(newPw)만 새 값으로 변경함
     *
     * 주의: 현재 암호화 없이 평문으로 저장됨
     *       → 실 서비스 적용 전 BCrypt 등 해시화 로직으로 교체 강력 권장
     *
     * 사용 위치:
     *   MemberController.resetPwPost()  → 비로그인 비밀번호 찾기 흐름
     *   MemberController.changePwPost() → 로그인 후 정보수정 흐름
     *
     * @param mid   비밀번호를 변경할 회원의 아이디
     * @param newPw 새 비밀번호 (현재 평문 저장)
     * @throws IllegalArgumentException 해당 mid의 회원이 없을 경우
     */
    @Override
    public void updatePassword(String mid, String newPw) {
        Member member = memberRepository.findByMid(mid)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));

        // 비밀번호만 변경, 나머지 필드(이름/이메일/지역)는 기존 값 유지
        // 암호화 없이 평문 저장 (추후 BCrypt 적용 예정)
        member.change(member.getMname(), member.getEmail(), member.getRegion(), newPw);
    }
}

/*
 * ========== MemberServiceImpl 변경 이력 ==========
 *
 * [최초 작성]
 * - register()   : DTO → Entity 변환 후 DB 저장, 생성된 id 반환
 * - readOne()    : mid로 회원 조회 → Entity → DTO 변환, role enum→String 수동 변환
 * - modify()     : mid로 회원 찾아 change() 메서드로 정보 수정 (dirty checking)
 * - remove()     : mid로 회원 찾아 deleteById()로 삭제
 * - checkId()    : existsByMid()로 아이디 존재 여부 반환
 * - checkEmail() : existsByEmail()로 이메일 존재 여부 반환
 *
 * [20260320 추가]
 * - findId()           : 이름+이메일로 회원 조회 → mid 반환 (없으면 null)
 * - checkMemberForPw() : 아이디+이메일 일치 여부 확인 (isPresent())
 * - updatePassword()   : 비밀번호 변경 (현재 암호화 없이 평문 저장)
 *
 * [20260323 수정]
 * - readOne(): ModelMapper 변환 후 role 수동 세팅 버그 수정
 *   (변환된 memberDTO를 반환하지 않고 새 map 결과를 반환하던 문제 수정)
 *
 * ========== MemberServiceImpl 메서드 목록 ==========
 * - register()         : 회원가입 → DTO→Entity 변환 후 DB 저장, id 반환
 * - readOne()          : 아이디로 회원 조회 → Entity→DTO 변환, role 수동 세팅 후 반환
 * - modify()           : 회원 정보 수정 → change() + dirty checking → UPDATE
 * - remove()           : 회원 탈퇴 → findByMid → deleteById
 * - checkId()          : 아이디 중복 체크 → existsByMid() boolean 반환
 * - checkEmail()       : 이메일 중복 체크 → existsByEmail() boolean 반환
 * - findId()           : 아이디 찾기 → findByMnameAndEmail → mid 반환 (null 가능)
 * - checkMemberForPw() : 비밀번호 찾기 본인확인 → findByMidAndEmail().isPresent()
 * - updatePassword()   : 비밀번호 변경 → change()로 newPw만 변경 (암호화 없음)
 *
 * ========== 참고 ==========
 * - @Transactional    : 클래스 레벨 선언 → 모든 메서드에 트랜잭션 자동 적용
 * - ModelMapper       : Entity ↔ DTO 자동 변환 (role 등 타입 다른 필드는 수동 처리 필요)
 * - dirty checking    : 트랜잭션 안에서 조회한 엔티티 변경 시 커밋 시점에 UPDATE 자동 실행
 * - updatePassword()  : 현재 평문 저장 → BCrypt 해시화 적용 강력 권장
 */