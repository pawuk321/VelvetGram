package org.telegram.messenger;

import android.app.Activity;

import com.google.android.recaptcha.Recaptcha;
import com.google.android.recaptcha.RecaptchaAction;

import org.telegram.tgnet.ConnectionsManager;

import java.util.Locale;

public class CaptchaController {

    private static class Request {
        private final int currentAccount;
        private final int requestToken;
        private final int generation;
        private boolean completed;
        // VelvetGram start
        private Runnable timeoutRunnable;
        // VelvetGram end

        private Request(int currentAccount, int requestToken, int generation) {
            this.currentAccount = currentAccount;
            this.requestToken = requestToken;
            this.generation = generation;
        }

        // VelvetGram start
        private synchronized void setTimeoutRunnable(Runnable runnable) {
            if (completed) {
                return;
            }
            this.timeoutRunnable = runnable;
        }

        private void done(String token) {
            final Runnable toCancel;
            synchronized (this) {
                if (completed) {
                    return;
                }
                completed = true;
                toCancel = timeoutRunnable;
                timeoutRunnable = null;
            }
            if (toCancel != null) {
                AndroidUtilities.cancelRunOnUIThread(toCancel);
            }
            ConnectionsManager.native_receivedCaptchaResult(currentAccount, requestToken, generation, token);
        }
        // VelvetGram end
    }

    public static void request(int currentAccount, int requestToken, int generation, String action, String key_id) {
        final Request finalRequest = new Request(currentAccount, requestToken, generation);

        final Activity activity = AndroidUtilities.getActivity();
        if (activity == null) {
            FileLog.e("CaptchaController: no activity found");
            finalRequest.done("RECAPTCHA_FAILED_NO_ACTIVITY");
            return;
        }

        // VelvetGram start
        final Runnable timeoutRunnable = () -> {
            FileLog.e("CaptchaController: timeout waiting for reCAPTCHA");
            finalRequest.done("RECAPTCHA_FAILED_TIMEOUT");
        };
        finalRequest.setTimeoutRunnable(timeoutRunnable);
        AndroidUtilities.runOnUIThread(timeoutRunnable, org.telegram.messenger.velvet.VelvetLoginHelper.VERIFICATION_TIMEOUT_MS);

        try {
            Recaptcha.getTasksClient(activity.getApplication(), key_id)
                .addOnSuccessListener(client -> {
                    try {
                        client.executeTask(getAction(action))
                            .addOnSuccessListener(token -> {
                                if (BuildVars.LOGS_ENABLED) {
                                    final String tokenPreview = token == null
                                        ? "null"
                                        : token.substring(0, Math.min(24, token.length())) + "...";

                                    FileLog.d("CaptchaController: got token for account=" + currentAccount
                                        + ", request=" + requestToken
                                        + ", generation=" + generation
                                        + ", token=" + tokenPreview
                                        + ", length=" + (token == null ? 0 : token.length()));
                                }

                                if (token == null) {
                                    finalRequest.done("RECAPTCHA_FAILED_TOKEN_NULL");
                                } else {
                                    finalRequest.done(token);
                                }
                            })
                            .addOnFailureListener(e -> {
                                FileLog.e("CaptchaController: executeTask failure", e);
                                finalRequest.done("RECAPTCHA_FAILED_TASK_EXCEPTION_" + formatException(e));
                            })
                            .addOnCanceledListener(() -> {
                                FileLog.e("CaptchaController: executeTask canceled");
                                finalRequest.done("RECAPTCHA_FAILED_TASK_CANCELED");
                            });
                    } catch (Throwable e) {
                        FileLog.e("CaptchaController: executeTask sync failure", e);
                        finalRequest.done("RECAPTCHA_FAILED_TASK_SYNC_EXCEPTION_" + formatThrowable(e));
                    }
                })
                .addOnFailureListener(e -> {
                    FileLog.e("CaptchaController: getTasksClient failure", e);
                    finalRequest.done("RECAPTCHA_FAILED_GETCLIENT_EXCEPTION_" + formatException(e));
                })
                .addOnCanceledListener(() -> {
                    FileLog.e("CaptchaController: getTasksClient canceled");
                    finalRequest.done("RECAPTCHA_FAILED_GETCLIENT_CANCELED");
                });
        } catch (Throwable e) {
            FileLog.e("CaptchaController: getTasksClient sync failure", e);
            finalRequest.done("RECAPTCHA_FAILED_GETCLIENT_SYNC_EXCEPTION_" + formatThrowable(e));
        }
        // VelvetGram end
    }

    private static RecaptchaAction getAction(String action) {
        if (action == null) {
            return RecaptchaAction.LOGIN;
        }
        switch (action) {
            case "login":
            case "LOGIN":
                return RecaptchaAction.LOGIN;
            case "signup":
            case "SIGNUP":
                return RecaptchaAction.SIGNUP;
            default:
                return RecaptchaAction.custom(action);
        }
    }

    private static String formatException(Exception e) {
        return formatThrowable(e);
    }

    // VelvetGram start
    private static String formatThrowable(Throwable e) {
        if (e == null) return "NULL";
        String msg = e.getMessage();
        if (msg == null || msg.trim().isEmpty()) {
            String name = e.getClass().getSimpleName();
            return (name == null || name.isEmpty()) ? "EXCEPTION" : name.toUpperCase(Locale.US);
        }
        return msg.trim().replaceAll("\\s+", "_").toUpperCase(Locale.US);
    }
    // VelvetGram end

}
