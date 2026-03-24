package com.library.project.library.repository;

import com.library.project.library.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * Member 엔티티의 DB 접근을 담당하는 리포지토리 인터페이스
 *
 * JpaRepository<Member, Long> 을 상속받으면 기본 CRUD 메서드가 자동 제공됨
 *   - save()      : 저장 / 수정 (id 있으면 UPDATE, 없으면 INSERT)
 *   - findById()  : PK로 단건 조회
 *   - findAll()   : 전체 조회
 *   - delete()    : 삭제
 *   - count()     : 전체 건수 조회
 *   등 기본 메서드는 별도 선언 없이 바로 사용 가능
 *
 * 여기서는 기본 CRUD 외에 프로젝트에서 필요한 쿼리 메서드를 추가 선언함
 * Spring Data JPA가 메서드 이름을 분석해서 자동으로 SQL을 생성함
 * (별도 @Query 없이 메서드 이름 규칙만으로 쿼리 완성)
 *
 * 사용 위치:
 *   MemberServiceImpl → 로그인, 회원가입, 정보수정, 아이디/비밀번호 찾기 등 대부분의 회원 로직
 *   RentalService     → 대출 처리 시 회원 조회
 *
 * 제네릭 타입 설명:
 *   JpaRepository<Member, Long>
 *     Member : 이 리포지토리가 관리하는 엔티티 타입
 *     Long   : Member의 PK(id) 타입
 */
public interface MemberRepository extends JpaRepository<Member, Long> {

    /**
     * 로그인 아이디(mid)로 회원 한 명을 조회하는 메서드
     *
     * 생성되는 SQL: SELECT * FROM member WHERE mid = ?
     * Optional 반환: 해당 mid의 회원이 없을 경우 null 대신 Optional.empty() 반환
     * → 호출부에서 .orElseThrow() 또는 .isPresent()로 안전하게 처리 가능
     *
     * 사용 위치: MemberServiceImpl.readOne() → 로그인, 마이페이지, 정보수정 등
     *
     * @param mid 조회할 로그인 아이디
     * @return 해당 mid를 가진 Member Optional (없으면 Optional.empty())
     */
    Optional<Member> findByMid(String mid);

    /**
     * 로그인 아이디(mid) 존재 여부를 확인하는 메서드
     *
     * 생성되는 SQL: SELECT COUNT(*) > 0 FROM member WHERE mid = ?
     * count 쿼리보다 가볍고, 존재 여부만 boolean으로 반환
     *
     * 사용 위치: MemberServiceImpl.checkId() → 회원가입 폼에서 AJAX 아이디 중복 체크
     *
     * @param mid 중복 확인할 로그인 아이디
     * @return true: 이미 존재하는 아이디 / false: 사용 가능한 아이디
     */
    boolean existsByMid(String mid);

    /**
     * 이메일 존재 여부를 확인하는 메서드
     *
     * 생성되는 SQL: SELECT COUNT(*) > 0 FROM member WHERE email = ?
     *
     * 사용 위치: MemberServiceImpl.checkEmail() → 회원가입 폼에서 AJAX 이메일 중복 체크
     *
     * @param email 중복 확인할 이메일 주소
     * @return true: 이미 등록된 이메일 / false: 사용 가능한 이메일
     */
    boolean existsByEmail(String email);

    /**
     * 이름과 이메일이 모두 일치하는 회원을 조회하는 메서드 (아이디 찾기용)
     *
     * 생성되는 SQL: SELECT * FROM member WHERE mname = ? AND email = ?
     * AND 조건: 이름과 이메일이 둘 다 일치해야 조회됨
     *
     * 사용 위치: MemberServiceImpl.findId() → 아이디 찾기 처리
     *   → 조회 성공 시 해당 회원의 mid를 반환하여 화면에 표시
     *
     * @param mname 입력한 이름
     * @param email 입력한 이메일
     * @return 이름+이메일이 일치하는 Member Optional (없으면 Optional.empty())
     */
    Optional<Member> findByMnameAndEmail(String mname, String email); // [추가: 20260320]

    /**
     * 아이디와 이메일이 모두 일치하는 회원을 조회하는 메서드 (비밀번호 찾기 본인확인용)
     *
     * 생성되는 SQL: SELECT * FROM member WHERE mid = ? AND email = ?
     * AND 조건: 아이디와 이메일이 둘 다 일치해야 조회됨
     *
     * 사용 위치: MemberServiceImpl.checkMemberForPw() → 비밀번호 찾기 전 본인확인
     *   → 조회 성공 시 비밀번호 재설정 페이지로 이동 허용
     *   → 조회 실패 시 본인확인 실패 처리
     *
     * @param mid   입력한 아이디
     * @param email 입력한 이메일
     * @return 아이디+이메일이 일치하는 Member Optional (없으면 Optional.empty())
     */
    Optional<Member> findByMidAndEmail(String mid, String email); // [추가: 20260320]
}

/*
 * ========== MemberRepository 변경 이력 ==========
 *
 * [최초 작성]
 * - findByMid()       : 로그인 아이디로 회원 단건 조회
 * - existsByMid()     : 아이디 중복 확인
 * - existsByEmail()   : 이메일 중복 확인
 *
 * [20260320 추가]
 * - findByMnameAndEmail() : 이름+이메일로 회원 조회 → 아이디 찾기 기능
 * - findByMidAndEmail()   : 아이디+이메일로 회원 조회 → 비밀번호 찾기 본인확인
 *
 * ========== MemberRepository 메서드 목록 ==========
 * - findByMid()            : 로그인 아이디(mid)로 회원 조회
 *                            → MemberServiceImpl.readOne() 에서 사용
 *                            → 로그인, 마이페이지, 정보수정 등
 *
 * - existsByMid()          : 아이디 존재 여부 확인 (boolean)
 *                            → MemberServiceImpl.checkId() 에서 사용
 *                            → 회원가입 AJAX 중복 체크
 *
 * - existsByEmail()        : 이메일 존재 여부 확인 (boolean)
 *                            → MemberServiceImpl.checkEmail() 에서 사용
 *                            → 회원가입 AJAX 중복 체크
 *
 * - findByMnameAndEmail()  : 이름+이메일로 회원 조회
 *                            → MemberServiceImpl.findId() 에서 사용
 *                            → 아이디 찾기 처리
 *
 * - findByMidAndEmail()    : 아이디+이메일로 회원 조회
 *                            → MemberServiceImpl.checkMemberForPw() 에서 사용
 *                            → 비밀번호 찾기 본인확인
 *
 * ========== 참고 ==========
 * - JpaRepository<Member, Long> 기본 제공 메서드:
 *   save(), findById(), findAll(), deleteById(), count(), existsById() 등
 * - Spring Data JPA 메서드 이름 규칙:
 *   findBy + 필드명 + And/Or + 필드명 → 자동으로 SQL 생성
 *   existsBy + 필드명 → COUNT 기반 boolean 반환 쿼리 자동 생성
 * - Optional 반환: null 체크 대신 .orElseThrow(), .isPresent(), .isEmpty() 사용 권장
 */