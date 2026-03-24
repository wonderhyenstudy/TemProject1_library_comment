package com.library.project.library.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 도서관 회원 정보를 저장하는 JPA 엔티티
 *
 * DB 테이블명: member (클래스명을 소문자로 변환한 기본값)
 * BaseEntity 를 상속받아 regDate(생성일), modDate(수정일) 필드를 자동으로 가짐
 *
 * 연관관계:
 *   Member 1 ─── N BookRequest  (희망 도서 신청)
 *   Member 1 ─── N Recommend    (도서 추천, 삭제 시 cascade)
 *
 * 사용 위치:
 *   MemberRepository    → DB CRUD
 *   MemberServiceImpl   → 비즈니스 로직 (로그인, 회원가입, 정보수정 등)
 *   MemberController    → 컨트롤러에서 DTO ↔ Entity 변환 후 사용
 *   RentalService       → 대출 처리 시 회원 조회
 */
@Entity             // JPA 엔티티 선언 → DB 테이블과 매핑됨
@Getter             // Lombok: 모든 필드의 getter 자동 생성 (setter는 의도적으로 미생성 → 불변성 유지)
@Builder            // Lombok: 빌더 패턴으로 객체 생성 가능 (예: Member.builder().mid("hong").build())
@AllArgsConstructor // Lombok: 모든 필드를 파라미터로 받는 생성자 자동 생성 (@Builder 사용 시 필요)
@NoArgsConstructor  // Lombok: 기본 생성자 자동 생성 (JPA 스펙상 기본 생성자 필수)
@ToString(exclude = {"recommends"})
// Lombok: toString() 자동 생성, recommends는 제외
// → recommends를 포함하면 Member→Recommend→Member 순환 참조로 StackOverflowError 발생 가능
public class Member extends BaseEntity {
    // BaseEntity 로부터 상속받는 필드 (눈에 보이지 않지만 DB 컬럼으로 생성됨):
    //   regDate  : 레코드 생성일시 (@CreatedDate)
    //   modDate  : 레코드 수정일시 (@LastModifiedDate)

    // ── 기본키(PK) ────────────────────────────────────────────────────────────
    @Id                                                  // JPA 기본키 지정
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // DB AUTO_INCREMENT 로 자동 증가
    private Long id; // 내부 관리용 PK (비즈니스 식별자가 아닌 DB 내부 키)

    // ── 연관관계: 희망 도서 신청 ───────────────────────────────────────────────
    @OneToMany(mappedBy = "member")
    // Member 1 : BookRequest N 관계
    // mappedBy = "member": 연관관계의 주인은 BookRequest.member 필드
    // → 이 List는 조회 전용이며, DB 외래키는 BookRequest 테이블에 있음
    // cascade 미설정: 회원 삭제 시 BookRequest는 자동 삭제되지 않음 (별도 처리 필요)
    @Builder.Default // 빌더 사용 시 기본값(new ArrayList<>())을 유지시킴
    // (없으면 빌더로 생성 시 null이 되어 NullPointerException 발생 가능)
    private List<BookRequest> bookRequests = new ArrayList<>();

    // ── 회원 식별 정보 ─────────────────────────────────────────────────────────
    @Column(length = 50, nullable = false, unique = true)
    // length=50   : DB 컬럼 VARCHAR(50)
    // nullable=false : NOT NULL 제약조건 (반드시 값이 있어야 함)
    // unique=true    : UNIQUE 제약조건 (중복 아이디 불가)
    private String mid; // 로그인 아이디 (사용자가 직접 입력하는 식별자)

    @Column(length = 100, nullable = false)
    // length=100: 해시된 비밀번호는 원문보다 길어지므로 충분한 길이 확보
    private String mpw; // 비밀번호 (실제 저장 시 BCrypt 등으로 해시화하여 저장 권장)

    @Column(length = 50, nullable = false)
    private String mname; // 회원 이름

    private String email;  // 이메일 주소 (@Column 생략 시 기본값: nullable=true, 컬럼명=필드명)
    private String region; // 지역 (예: 서울, 부산 등)

    // ── 권한(Role) ─────────────────────────────────────────────────────────────
    @Enumerated(EnumType.STRING)
    // EnumType.STRING  : DB에 "USER", "ADMIN" 문자열로 저장
    // EnumType.ORDINAL : DB에 0, 1 숫자로 저장 (enum 순서 변경 시 데이터 깨짐 → 비권장)
    private Role role; // 권한 구분 (USER: 일반회원 / ADMIN: 관리자)

    /**
     * 회원 권한을 나타내는 내부 열거형(enum)
     * DB 에는 "USER" 또는 "ADMIN" 문자열로 저장됨 (@Enumerated(EnumType.STRING))
     * AdminCheckInterceptor 에서 role == "ADMIN" 여부를 비교하는 데 사용
     */
    public enum Role {
        USER,  // 일반 회원 → 마이페이지, 대출 신청 등 사용 가능
        ADMIN  // 관리자    → 공지 등록, 전체 대출 관리 등 추가 접근 가능
    }

    // ── 연관관계: 도서 추천 ───────────────────────────────────────────────────
    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL, orphanRemoval = true)
    // Member 1 : Recommend N 관계
    // mappedBy = "member"   : 연관관계의 주인은 Recommend.member 필드
    // cascade = ALL         : 회원 삭제 시 해당 회원의 추천 기록도 함께 삭제 (전파)
    // orphanRemoval = true  : 부모(Member)와의 관계가 끊긴 Recommend를 DB에서 자동 삭제
    //                         → cascade + orphanRemoval 조합으로 완전한 고아 객체 제거 보장
    @Builder.Default // 빌더 사용 시 null 방지용 기본값 유지
    private List<Recommend> recommends = new ArrayList<>();

    // ── 정보 수정 메서드 ──────────────────────────────────────────────────────

    /**
     * 회원 정보를 수정하는 메서드 (마이페이지 수정 시 호출)
     *
     * JPA 엔티티는 setter를 열어두는 대신 이처럼 의미 있는 메서드를 통해 값을 변경한다.
     * (도메인 주도 설계 원칙: 엔티티 내부에서 상태 변경 책임을 가짐)
     * 변경 후 트랜잭션이 끝나면 JPA 변경 감지(dirty checking)에 의해 UPDATE 쿼리가 자동 실행됨
     *
     * 호출 위치: MemberServiceImpl.modify() → 이 메서드 호출 → JPA dirty checking → DB UPDATE
     *
     * @param mname  변경할 이름
     * @param email  변경할 이메일
     * @param region 변경할 지역
     * @param mpw    변경할 비밀번호 (해시화된 값을 넘겨야 함)
     */
    public void change(String mname, String email, String region, String mpw) {
        this.mname = mname;
        this.email = email;
        this.region = region;
        this.mpw = mpw;
    }
}

/*
 * ========== Member 엔티티 변경 이력 ==========
 *
 * [최초 작성]
 * 1. 기본 필드 정의
 *    - id(PK, AUTO_INCREMENT), mid(unique), mpw, mname, email, region, role
 *    - BaseEntity 상속으로 regDate, modDate 자동 관리
 *
 * 2. 연관관계 설정
 *    - BookRequest : @OneToMany(mappedBy="member") - cascade 없음
 *    - Recommend   : @OneToMany(mappedBy="member", cascade=ALL, orphanRemoval=true)
 *                    → 회원 삭제 시 추천 기록 자동 삭제
 *
 * 3. 내부 enum Role 추가
 *    - USER(일반 회원), ADMIN(관리자) 두 가지 권한
 *    - @Enumerated(EnumType.STRING) 으로 DB에 문자열 저장
 *
 * 4. change() 메서드 추가
 *    - 마이페이지 수정 시 이름/이메일/지역/비밀번호 일괄 변경
 *    - setter 대신 도메인 메서드로 상태 변경 (JPA dirty checking 활용)
 *
 * ========== Member 필드 목록 ==========
 * - id       : Long   / PK, AUTO_INCREMENT
 * - mid      : String / 로그인 아이디 (unique, not null, max 50)
 * - mpw      : String / 비밀번호 (not null, max 100)
 * - mname    : String / 이름 (not null, max 50)
 * - email    : String / 이메일
 * - region   : String / 지역
 * - role     : Role   / 권한 (USER / ADMIN)
 * - regDate  : (BaseEntity 상속) 생성일시
 * - modDate  : (BaseEntity 상속) 수정일시
 *
 * ========== Member 메서드 목록 ==========
 * - change() : 회원 정보 수정 (mname, email, region, mpw 일괄 변경)
 *              → MemberServiceImpl.modify() 에서 호출
 *              → JPA dirty checking 으로 트랜잭션 종료 시 UPDATE 자동 실행
 *
 * ========== 참고 ==========
 * - @Getter 만 선언, @Setter 없음 → 불변성 유지, 무분별한 값 변경 방지
 * - @ToString(exclude={"recommends"}) → 순환 참조 방지 (StackOverflowError 예방)
 * - @Builder.Default → 빌더 사용 시 List 필드 null 방지
 * - cascade=ALL + orphanRemoval=true → Recommend 완전 고아 객체 제거 보장
 */