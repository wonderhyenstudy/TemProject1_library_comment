package com.library.project.library.exception;

/**
 * 로그인이 필요한 기능에 비로그인 사용자가 접근했을 때 발생하는 커스텀 예외 클래스
 *
 * RuntimeException을 상속받아 비검사 예외(Unchecked Exception)로 구현
 * → 메서드 시그니처에 throws 선언 없이 어디서든 자유롭게 던질 수 있음
 * → 검사 예외(Checked Exception)와 달리 호출부에서 try-catch 강제 아님
 *
 * 발생 위치: SessionHelper.getRequiredMemberInfo()
 *   → 세션에 loginInfo가 없을 때 (비로그인 상태) throw new NotLoginException()
 *
 * 처리 권장 위치: 전역 예외 핸들러 (@ControllerAdvice + @ExceptionHandler)
 *   → 일반 요청: 로그인 페이지(/member/login)로 redirect
 *   → AJAX 요청: HTTP 401 상태코드 + 에러 메시지 JSON 응답
 *
 * 사용 흐름:
 *   비로그인 사용자가 로그인 필수 기능 접근
 *     → SessionHelper.getRequiredMemberInfo() 호출
 *       → loginInfo == null → throw new NotLoginException()
 *         → @ControllerAdvice 에서 포착하여 로그인 페이지로 이동
 */
public class NotLoginException extends RuntimeException {

    /**
     * 커스텀 메시지를 지정할 수 있는 생성자
     * 상황에 따라 다른 메시지를 전달하고 싶을 때 사용
     *
     * 사용 예시:
     *   throw new NotLoginException("추천 기능은 로그인이 필요합니다.");
     *
     * @param message 예외 발생 시 전달할 메시지 (e.getMessage()로 꺼낼 수 있음)
     */
    public NotLoginException(String message) {
        super(message); // RuntimeException(message) 호출 → 예외 메시지 설정
    }

    /**
     * 기본 메시지("로그인이 필요합니다.")를 사용하는 기본 생성자
     * 별도 메시지 없이 간단하게 예외를 던질 때 사용
     *
     * 사용 예시:
     *   throw new NotLoginException();
     *
     * SessionHelper.getRequiredMemberInfo()에서 이 생성자를 사용함
     */
    public NotLoginException() {
        super("로그인이 필요합니다."); // 기본 예외 메시지 고정
    }
}

/*
 * ========== NotLoginException 변경 이력 ==========
 *
 * [최초 작성]
 * 1. NotLoginException(String message)
 *    - 커스텀 메시지를 지정하는 생성자
 *    - 기능별로 다른 안내 메시지가 필요할 때 사용
 *
 * 2. NotLoginException()
 *    - 기본 메시지 "로그인이 필요합니다." 고정 생성자
 *    - SessionHelper.getRequiredMemberInfo()에서 사용
 *
 * ========== NotLoginException 구조 ==========
 * - 상속: RuntimeException (비검사 예외 → throws 선언 불필요)
 * - 발생 위치: SessionHelper.getRequiredMemberInfo()
 * - 처리 위치: @ControllerAdvice + @ExceptionHandler(NotLoginException.class)
 *
 * ========== 참고 ==========
 * - RuntimeException 상속 이유:
 *   검사 예외(Exception 직접 상속)는 모든 호출부에서 try-catch 또는 throws 선언이 강제됨
 *   → 로그인 체크처럼 광범위하게 사용되는 예외는 RuntimeException으로 만드는 것이 관례
 * - @ControllerAdvice 처리 예시:
 *   @ExceptionHandler(NotLoginException.class)
 *   public String handleNotLogin() {
 *       return "redirect:/member/login";
 *   }
 */