package org.telegram.messenger.velvet;

import java.util.Locale;

/**
 * Pure helper for VelvetGram login diagnostics and verification guardrails.
 */
public final class VelvetLoginHelper {

    public static final int OFFICIAL_ANDROID_APP_ID = 4;
    public static final int ERROR_CODE_CANCELLED = -1000;
    public static final long VERIFICATION_TIMEOUT_MS = 15_000L;
    public static final long SEND_CODE_TIMEOUT_MS = 45_000L;

    private VelvetLoginHelper() {
    }

    public static boolean isDefaultAppId(int appId, boolean usingDefaultBuildFlag) {
        return usingDefaultBuildFlag || appId == OFFICIAL_ANDROID_APP_ID || appId <= 0;
    }

    public static boolean shouldShowFallbackError(int errorCode) {
        return errorCode != ERROR_CODE_CANCELLED;
    }

    public static boolean isOfficialAppIdRestrictionError(int errorCode, String errorText) {
        String upper = errorText == null ? "" : errorText.trim().toUpperCase(Locale.US);
        if (upper.contains("AUTH_KEY_DUPLICATED")) {
            return false;
        }
        if (errorCode == 406) {
            return true;
        }
        if (upper.isEmpty()) {
            return false;
        }
        return upper.contains("UPDATE_APP_TO_LOGIN")
                || upper.contains("APP_VERSION_OUTDATED")
                || upper.contains("API_ID_PUBLISHED_FLOOD")
                || upper.contains("API_ID_INVALID")
                || upper.contains("RECAPTCHA_CHECK")
                || upper.contains("RECAPTCHA_FAILED")
                || upper.contains("INTEGRITY_CHECK_")
                || upper.contains("PLAYINTEGRITY_")
                || upper.contains("FIREBASE_SMS_")
                || upper.contains("SEND_CODE_UNAVAILABLE")
                || upper.contains("PHONE_NUMBER_APP_SIGNUP_FORBIDDEN")
                || upper.contains("SMS_CODE_CREATE_FAILED");
    }

    public static String formatErrorCodeAndText(int errorCode, String errorText) {
        String trimmed = errorText == null ? "" : errorText.trim();
        if (trimmed.isEmpty()) {
            return "Error " + errorCode;
        }
        if (errorCode != 0) {
            return errorCode + ": " + trimmed;
        }
        return trimmed;
    }

    public static String formatUnhandledSendCodeError(
            int errorCode,
            String errorText,
            boolean usingDefaultAppId,
            String defaultAppIdHint,
            String genericErrorPrefix
    ) {
        String details = formatErrorCodeAndText(errorCode, errorText);
        if (usingDefaultAppId && isOfficialAppIdRestrictionError(errorCode, errorText)) {
            String hint = defaultAppIdHint == null ? "" : defaultAppIdHint.trim();
            if (!hint.isEmpty()) {
                return hint + "\n\n(" + details + ")";
            }
        }
        String prefix = genericErrorPrefix == null ? "" : genericErrorPrefix.trim();
        if (prefix.isEmpty()) {
            return details;
        }
        return prefix + "\n\n(" + details + ")";
    }

    public static String formatResendError(String baseMessage, String errorText) {
        String base = baseMessage == null ? "" : baseMessage.trim();
        String trimmedError = errorText == null ? "" : errorText.trim();
        if (trimmedError.isEmpty()) {
            return base;
        }
        if (base.isEmpty()) {
            return trimmedError;
        }
        return base + "\n\n(" + trimmedError + ")";
    }

    public static String formatResendError(
            int errorCode,
            String errorText,
            boolean usingDefaultAppId,
            String defaultAppIdHint,
            String baseMessage
    ) {
        boolean hasDetails = errorCode != 0 || (errorText != null && !errorText.trim().isEmpty());
        if (!hasDetails) {
            return baseMessage == null ? "" : baseMessage.trim();
        }
        return formatUnhandledSendCodeError(
                errorCode,
                errorText,
                usingDefaultAppId,
                defaultAppIdHint,
                baseMessage
        );
    }

    public static String formatSendCodeTimeoutError(
            boolean isOfflineOrConnecting,
            String offlineMessage,
            String timeoutMessage
    ) {
        String primary = isOfflineOrConnecting ? offlineMessage : timeoutMessage;
        String fallback = isOfflineOrConnecting ? timeoutMessage : offlineMessage;
        if (primary != null && !primary.trim().isEmpty()) {
            return primary.trim();
        }
        if (fallback != null && !fallback.trim().isEmpty()) {
            return fallback.trim();
        }
        return "SEND_CODE_TIMEOUT";
    }
}
