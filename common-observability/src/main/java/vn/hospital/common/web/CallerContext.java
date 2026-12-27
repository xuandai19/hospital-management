package vn.hospital.common.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import vn.hospital.common.error.BusinessException;

/**
 * Kiểm soát quyền ở mức dữ liệu: người dùng vai trò PATIENT chỉ được thao tác trên hồ sơ của chính mình.
 * Các header này do api-gateway ghi đè từ JWT; service không được publish trực tiếp ra Internet.
 */
public final class CallerContext {
    private CallerContext() {
    }

    public static void requirePatientAccess(long patientId) {
        Long own = restrictedPatientId();
        if (own != null && own != patientId) {
            throw BusinessException.forbidden("Bạn chỉ được truy cập dữ liệu của chính mình");
        }
    }

    /** Với PATIENT: ép bộ lọc về id của chính họ; vai trò khác giữ nguyên bộ lọc yêu cầu. */
    public static Long scopePatientId(Long requested) {
        Long own = restrictedPatientId();
        if (own == null) {
            return requested;
        }
        if (requested != null && !requested.equals(own)) {
            throw BusinessException.forbidden("Bạn chỉ được truy cập dữ liệu của chính mình");
        }
        return own;
    }

    private static Long restrictedPatientId() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        if (!"PATIENT".equals(request.getHeader(Headers.USER_ROLE))) {
            return null;
        }
        try {
            return Long.valueOf(request.getHeader(Headers.PATIENT_ID));
        } catch (NumberFormatException e) {
            throw BusinessException.forbidden("Token PATIENT thiếu patientId hợp lệ");
        }
    }
}
