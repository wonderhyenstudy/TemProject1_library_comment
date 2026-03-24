package com.library.project.library.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * 회원 정보를 화면(View) ↔ 컨트롤러 ↔ 서비스 계층 간에 주고받기 위한 DTO
 *
 * DTO(Data Transfer Object): 계층 간 데이터 전달 전용 객체
 * Entity(Member)와 분리하여 사용함으로써:
 *   - 화면에 노출하면 안 되는 필드(예: 내부 PK)를 숨길 수 있음
 *   - 유효성 검증 애너테이션을 DTO에만 적용하여 Entity를 깔끔하게 유지
 *   - 계층 간 결합도를 낮춤
 *
 * 사용 위치:
 *   MemberController  → 폼 데이터 수신, 세션 저장(loginInfo), 모델 전달
 *   MemberServiceImpl → Entity ↔ DTO 변환, 비즈니스 로직 처리
 *
 * 변환 흐름:
 *   [회원가입] 폼 → MemberDTO → MemberServiceImpl → Member(Entity) → DB 저장
 *   [조회]    DB → Member(Entity) → MemberServiceImpl → MemberDTO → 컨트롤러/뷰
 */
@Data            // Lombok: getter + setter + toString + equals + hashCode 자동 생성
@Builder         // Lombok: 빌더 패턴으로 객체 생성 가능
@AllArgsConstructor // Lombok: 모든 필드를 파라미터로 받는 생성자 자동 생성 (@Builder 사용 시 필요)
@NoArgsConstructor  // Lombok: 기본 생성자 자동 생성 (Spring MVC 폼 바인딩 시 필요)
public class MemberDTO {

    // ── 내부 식별자 ──────────────────────────────────────────────────────────
    private Long id; // DB 자동생성 PK (화면에서 직접 입력하지 않는 내부 관리용 값)

    // ── 로그인 아이디 ─────────────────────────────────────────────────────────
    @NotEmpty          // null 및 빈 문자열("") 불허 → 필수 입력값
    @Size(min = 4, max = 20) // 최소 4자 ~ 최대 20자 제한
    private String mid; // 로그인 아이디 (회원가입 시 중복 체크 대상, Member.mid 에 매핑)

    // ── 비밀번호 ──────────────────────────────────────────────────────────────
    @NotEmpty // 빈 비밀번호 불허
    private String mpw; // 비밀번호 (실제 저장 전 해시화 처리 권장)

    // ── 회원 이름 ─────────────────────────────────────────────────────────────
    @NotEmpty // 이름 필수 입력
    private String mname; // 회원 이름

    // ── 이메일 ────────────────────────────────────────────────────────────────
    @Email     // 이메일 형식 검증 (예: xxx@xxx.xx 형태가 아니면 에러)
    @NotEmpty  // 빈 이메일 불허
    private String email; // 이메일 주소 (아이디 찾기, 중복 체크에도 사용)

    // ── 부가 정보 ─────────────────────────────────────────────────────────────
    private String region; // 지역 (예: 서울, 부산 등 / 유효성 검증 없음 → 선택 입력)

    // ── 권한 ──────────────────────────────────────────────────────────────────
    // Member 엔티티에서는 enum Role로 관리되지만,
    // DTO에서는 String으로 받아서 뷰와 편리하게 주고받음
    // AdminCheckInterceptor에서 "ADMIN" 문자열과 직접 비교하는 데 사용
    private String role; // 권한 문자열 ("USER" 또는 "ADMIN")

    // ── 날짜 정보 (BaseEntity 상속 필드) ─────────────────────────────────────
    // DB에서 조회 시 채워지는 값으로, 폼 입력 대상이 아님
    private LocalDateTime regDate;  // 회원 가입일시 (생성일)
    private LocalDateTime modDate;  // 회원 정보 최종 수정일시
}

/*
 * ========== MemberDTO 변경 이력 ==========
 *
 * [최초 작성]
 * 1. 기본 필드 정의
 *    - id, mid, mpw, mname, email, region, role, regDate, modDate
 *
 * 2. 유효성 검증 애너테이션 적용
 *    - mid    : @NotEmpty + @Size(min=4, max=20)
 *    - mpw    : @NotEmpty
 *    - mname  : @NotEmpty
 *    - email  : @Email + @NotEmpty
 *    - region, role, regDate, modDate : 검증 없음 (선택값 또는 시스템 자동 생성값)
 *
 * ========== MemberDTO 필드 목록 ==========
 * - id       : Long          / 내부 PK (DB 자동생성, 폼 입력 아님)
 * - mid      : String        / 로그인 아이디 (@NotEmpty, 4~20자)
 * - mpw      : String        / 비밀번호 (@NotEmpty)
 * - mname    : String        / 이름 (@NotEmpty)
 * - email    : String        / 이메일 (@Email, @NotEmpty)
 * - region   : String        / 지역 (선택 입력)
 * - role     : String        / 권한 문자열 ("USER" / "ADMIN")
 * - regDate  : LocalDateTime / 가입일시 (조회 시 채워짐)
 * - modDate  : LocalDateTime / 수정일시 (조회 시 채워짐)
 *
 * ========== 참고 ==========
 * - @Valid 를 컨트롤러 파라미터에 붙여야 이 애너테이션들이 실제로 작동함
 *   예) joinPost(@Valid MemberDTO memberDTO, BindingResult bindingResult)
 * - 검증 실패 시 BindingResult.hasErrors() == true → 에러 목록 처리
 * - role 필드: Entity에서는 enum(Role.USER/ADMIN), DTO에서는 String("USER"/"ADMIN")
 *   → 변환은 MemberServiceImpl 에서 담당
 */