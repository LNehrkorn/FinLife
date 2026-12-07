package finlife.app.controller

import finlife.engine.RuleViolation
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/** A refused game rule is a conflict with the current state (RFC 7807). */
@RestControllerAdvice
class ErrorHandler {
    @ExceptionHandler
    fun ruleViolation(e: RuleViolation): ProblemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.message)
}
