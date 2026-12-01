package com.vietcar.rental.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public Object handleBadRequest(IllegalArgumentException ex, HttpServletRequest request, Model model) {
        log.warn("Bad request at [{}]: {}", request.getRequestURI(), ex.getMessage());

        if (isApiRequest(request)) {
            return buildJsonError(HttpStatus.BAD_REQUEST, "BAD_REQUEST", ex.getMessage(), request.getRequestURI());
        }

        model.addAttribute("statusCode", 400);
        model.addAttribute("errorTitle", "Yêu cầu không hợp lệ");
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/custom-error";
    }

    @ExceptionHandler({AccessDeniedException.class, SecurityException.class})
    public Object handleForbidden(Exception ex, HttpServletRequest request, Model model) {
        log.warn("Access denied at [{}]: {}", request.getRequestURI(), ex.getMessage());

        if (isApiRequest(request)) {
            return buildJsonError(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "Bạn không có quyền truy cập tài nguyên này.", request.getRequestURI());
        }

        model.addAttribute("statusCode", 403);
        model.addAttribute("errorTitle", "Truy cập bị từ chối (403)");
        model.addAttribute("errorMessage", "Tài khoản của bạn không được cấp quyền thực hiện thao tác này.");
        return "error/403";
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleNotFound(NoResourceFoundException ex, HttpServletRequest request, Model model) {
        if (isApiRequest(request)) {
            return buildJsonError(HttpStatus.NOT_FOUND, "NOT_FOUND",
                    "Đường dẫn API không tồn tại.", request.getRequestURI());
        }

        model.addAttribute("statusCode", 404);
        model.addAttribute("errorTitle", "Không tìm thấy trang (404)");
        model.addAttribute("errorMessage", "Trang hoặc tài nguyên bạn yêu cầu không tồn tại hoặc đã bị di chuyển.");
        return "error/404";
    }

    @ExceptionHandler(Exception.class)
    public Object handleGenericException(Exception ex, HttpServletRequest request, Model model) {
        log.error("Unhandled server error at [{}]", request.getRequestURI(), ex);

        if (isApiRequest(request)) {
            return buildJsonError(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR",
                    "Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau.", request.getRequestURI());
        }

        model.addAttribute("statusCode", 500);
        model.addAttribute("errorTitle", "Lỗi xử lý hệ thống (500)");
        model.addAttribute("errorMessage", "Hệ thống đang gặp sự cố tạm thời. Vui lòng quay lại trang chủ và thử lại.");
        return "error/500";
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String accept = request.getHeader("Accept");
        return (uri != null && uri.startsWith("/api/"))
                || (accept != null && accept.contains("application/json"));
    }

    private ResponseEntity<Map<String, Object>> buildJsonError(HttpStatus status, String code,
                                                               String message, String path) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("error", code);
        body.put("message", message);
        body.put("path", path);
        return ResponseEntity.status(status).body(body);
    }
}