package com.maduka.rentmanager.ui.login;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.maduka.rentmanager.R;
import com.maduka.rentmanager.data.AuthErrorCodes;
import com.maduka.rentmanager.data.AuthRepository;
import com.maduka.rentmanager.data.FirebaseManager;
import com.maduka.rentmanager.ui.common.Motion;
import com.maduka.rentmanager.ui.shell.MainActivity;
import com.maduka.rentmanager.util.EdgeToEdge;
import com.maduka.rentmanager.util.LocaleHelper;
import com.maduka.rentmanager.util.Prefs;
import com.maduka.rentmanager.util.VerseProvider;

public class LoginActivity extends AppCompatActivity {
    public static final String EXTRA_ROLE = "extra_role";

    private final AuthRepository authRepository = new AuthRepository();

    private Button btnLanguage, btnSignIn;
    private TextInputLayout tilIdentifier, tilPassword;
    private TextInputEditText etIdentifier, etPassword;
    private CheckBox cbRememberMe;
    private TextView tvVerseText, tvVerseReference, tvLoginBanner, tvForgotPassword;
    private ImageView ivLoginBanner;
    private LinearLayout loginBanner;
    private View loginForm;
    private ProgressBar signInProgress;
    private boolean busy;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase, Prefs.get(newBase).language()));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Firebase Auth persists the session on disk by itself. Remember Me only records which
        // role to reopen. This does not sign anyone out — a returning user with a live session
        // skips straight to MainActivity. Unchecking Remember Me still skips this shortcut.
        Prefs earlyPrefs = Prefs.get(this);
        if (earlyPrefs.isRememberMe() && authRepository.currentUid() != null && earlyPrefs.rememberedRole() != null) {
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra(EXTRA_ROLE, earlyPrefs.rememberedRole());
            startActivity(intent);
            finish();
            return;
        }

        setContentView(R.layout.activity_login);

        View root = findViewById(R.id.loginRoot);
        EdgeToEdge.applyTopInset(root);

        btnLanguage = findViewById(R.id.btnLanguage);
        tilIdentifier = findViewById(R.id.tilIdentifier);
        tilPassword = findViewById(R.id.tilPassword);
        etIdentifier = findViewById(R.id.etIdentifier);
        etPassword = findViewById(R.id.etPassword);
        cbRememberMe = findViewById(R.id.cbRememberMe);
        btnSignIn = findViewById(R.id.btnSignIn);
        tvVerseText = findViewById(R.id.tvVerseText);
        tvVerseReference = findViewById(R.id.tvVerseReference);
        loginForm = findViewById(R.id.loginForm);
        loginBanner = findViewById(R.id.loginBanner);
        ivLoginBanner = findViewById(R.id.ivLoginBanner);
        tvLoginBanner = findViewById(R.id.tvLoginBanner);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        signInProgress = findViewById(R.id.signInProgress);

        Prefs prefs = Prefs.get(this);
        btnLanguage.setText(prefs.language().equals("sw") ? "SW" : "EN");
        btnLanguage.setOnClickListener(v -> {
            if (busy) return;
            String next = prefs.language().equals("sw") ? "en" : "sw";
            prefs.setLanguage(next);
            recreate();
        });

        int verseIndex = VerseProvider.indexFor(prefs.signInCount());
        String[] verseTexts = getResources().getStringArray(R.array.verse_texts);
        String[] verseReferences = getResources().getStringArray(R.array.verse_references);
        tvVerseText.setText("\u201c" + verseTexts[verseIndex] + "\u201d");
        tvVerseReference.setText("\u2014 " + verseReferences[verseIndex]);

        if (prefs.isRememberMe() && prefs.rememberedIdentifier() != null) {
            etIdentifier.setText(prefs.rememberedIdentifier());
        }

        TextWatcher clearOnEdit = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!busy) clearProblem();
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        etIdentifier.addTextChangedListener(clearOnEdit);
        etPassword.addTextChangedListener(clearOnEdit);

        btnSignIn.setOnClickListener(v -> signIn());
        tvForgotPassword.setOnClickListener(v -> forgotPassword());
    }

    private void signIn() {
        if (busy) return;
        String identifier = textOf(etIdentifier);
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();
        clearProblem();

        boolean missingIdentifier = identifier.isEmpty();
        boolean missingPassword = password.isEmpty();
        if (missingIdentifier) {
            tilIdentifier.setError(getString(R.string.login_error_identifier_required));
        }
        if (missingPassword) {
            tilPassword.setError(getString(R.string.login_error_password_required));
        }
        if (missingIdentifier || missingPassword) {
            showProblem(getString(missingIdentifier
                    ? R.string.login_error_identifier_required
                    : R.string.login_error_password_required));
            return;
        }

        setBusy(true);
        authRepository.signIn(identifier, password, new FirebaseManager.Callback<AuthRepository.AuthResult>() {
            @Override
            public void onSuccess(AuthRepository.AuthResult result) {
                if (isFinishing() || isDestroyed()) return;
                Prefs prefs = Prefs.get(LoginActivity.this);
                prefs.setRememberMe(cbRememberMe.isChecked(), result.role.name(), identifier);
                prefs.bumpSignInCount();

                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                intent.putExtra(EXTRA_ROLE, result.role.name());
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(String code) {
                if (isFinishing() || isDestroyed()) return;
                setBusy(false);
                String message = getString(AuthErrorCodes.messageRes(code));
                if (AuthErrorCodes.WRONG_PASSWORD.equals(code)) {
                    tilPassword.setError(message);
                } else if (AuthErrorCodes.IDENTIFIER_UNKNOWN.equals(code)
                        || AuthErrorCodes.USER_NOT_FOUND.equals(code)
                        || AuthErrorCodes.INVALID_EMAIL.equals(code)) {
                    tilIdentifier.setError(message);
                }
                showProblem(message);
            }
        });
    }

    private void forgotPassword() {
        if (busy) return;
        String identifier = textOf(etIdentifier);
        if (identifier.isEmpty()) {
            tilIdentifier.setError(getString(R.string.login_error_identifier_required));
            showProblem(getString(R.string.login_forgot_need_identifier));
            return;
        }
        clearProblem();
        setBusy(true);
        tvLoginBanner.setText(R.string.login_reset_sending);
        showInfo(getString(R.string.login_reset_sending));

        authRepository.requestPasswordReset(identifier, new FirebaseManager.Callback<AuthRepository.PasswordReset>() {
            @Override
            public void onSuccess(AuthRepository.PasswordReset result) {
                if (isFinishing() || isDestroyed()) return;
                setBusy(false);
                if (result.kind == AuthRepository.PasswordReset.Kind.SENT) {
                    String message = getString(R.string.login_reset_sent_format, result.detail);
                    showInfo(message);
                    new AlertDialog.Builder(LoginActivity.this)
                            .setTitle(R.string.login_reset_sent_title)
                            .setMessage(message)
                            .setPositiveButton(R.string.action_close, null)
                            .show();
                } else if (result.kind == AuthRepository.PasswordReset.Kind.SYNTHETIC) {
                    String message = getString(R.string.login_reset_synthetic_message, result.detail);
                    showProblem(getString(R.string.login_reset_synthetic_title));
                    new AlertDialog.Builder(LoginActivity.this)
                            .setTitle(R.string.login_reset_synthetic_title)
                            .setMessage(message)
                            .setPositiveButton(R.string.action_close, null)
                            .show();
                } else {
                    tilIdentifier.setError(getString(R.string.login_reset_not_found));
                    showProblem(getString(R.string.login_reset_not_found));
                }
            }

            @Override
            public void onError(String code) {
                if (isFinishing() || isDestroyed()) return;
                setBusy(false);
                showProblem(getString(AuthErrorCodes.messageRes(code)));
            }
        });
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        btnSignIn.setEnabled(!busy);
        btnSignIn.setAlpha(busy ? 0.65f : 1f);
        btnSignIn.setText(busy ? R.string.login_signing_in : R.string.login_sign_in);
        signInProgress.setVisibility(busy ? View.VISIBLE : View.GONE);
        etIdentifier.setEnabled(!busy);
        etPassword.setEnabled(!busy);
        cbRememberMe.setEnabled(!busy);
        tvForgotPassword.setEnabled(!busy);
        tvForgotPassword.setAlpha(busy ? 0.5f : 1f);
        btnLanguage.setEnabled(!busy);
    }

    private void showProblem(String message) {
        tvLoginBanner.setText(message);
        tvLoginBanner.setTextColor(ContextCompat.getColor(this, R.color.md_status_bad_fg));
        loginBanner.setBackgroundResource(R.drawable.bg_status_overdue);
        ivLoginBanner.setImageResource(R.drawable.ic_ph_warning_circle);
        ivLoginBanner.setImageTintList(ContextCompat.getColorStateList(this, R.color.md_status_bad_fg));
        Motion.reveal(loginBanner);
        Motion.shake(loginForm);
    }

    private void showInfo(String message) {
        tvLoginBanner.setText(message);
        tvLoginBanner.setTextColor(ContextCompat.getColor(this, R.color.md_accent_300));
        loginBanner.setBackgroundResource(R.drawable.bg_toast_info);
        ivLoginBanner.setImageResource(R.drawable.ic_ph_info);
        ivLoginBanner.setImageTintList(ContextCompat.getColorStateList(this, R.color.md_accent_300));
        Motion.reveal(loginBanner);
    }

    private void clearProblem() {
        tilIdentifier.setError(null);
        tilPassword.setError(null);
        if (loginBanner.getVisibility() == View.VISIBLE) {
            Motion.hide(loginBanner);
        }
    }

    private static String textOf(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }
}
