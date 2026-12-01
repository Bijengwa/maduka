package com.maduka.rentmanager.data;

import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.maduka.rentmanager.data.model.UserRole;
import com.maduka.rentmanager.util.LoginKeyUtil;

public class AuthRepository {
    private final FirebaseManager fb = FirebaseManager.get();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private UserRole cachedRole;

    public static class AuthResult {
        public final String uid;
        public final UserRole role;
        public AuthResult(String uid, UserRole role) { this.uid = uid; this.role = role; }
    }

    /** Outcome of a forgot-password request. {@code detail} is a masked inbox, the hidden
     * synthetic address, or null when nothing matched. */
    public static final class PasswordReset {
        public enum Kind { SENT, SYNTHETIC, NOT_FOUND }

        public final Kind kind;
        public final String detail;

        private PasswordReset(Kind kind, String detail) {
            this.kind = kind;
            this.detail = detail;
        }

        public static PasswordReset sent(String maskedEmail) { return new PasswordReset(Kind.SENT, maskedEmail); }
        public static PasswordReset synthetic(String authEmail) { return new PasswordReset(Kind.SYNTHETIC, authEmail); }
        public static PasswordReset notFound() { return new PasswordReset(Kind.NOT_FOUND, null); }
    }

    /**
     * Resolves the free-text identifier (phone, username, or email) against
     * the public login_index/{role} node to find the Firebase Auth email,
     * then signs in with that email + the entered password. The user no
     * longer picks a role up front: this tries each role's login_index in
     * turn (super_admins, admins, tenants) and signs in under whichever
     * role actually has an entry for the sanitized identifier.
     *
     * If nothing is indexed but the identifier itself is an email, signs in
     * with that address and then reads the profile nodes to learn the role.
     * A failed password never calls {@link FirebaseAuth#signOut()}; the
     * existing session stays until the person explicitly signs out.
     */
    public void signIn(String identifier, String password, FirebaseManager.Callback<AuthResult> cb) {
        String key = LoginKeyUtil.sanitize(identifier);
        String typed = identifier == null ? "" : identifier.trim();
        tryRole(UserRole.values(), 0, key, typed, password, cb);
    }

    private void tryRole(UserRole[] roles, int index, String key, String typed, String password,
                          FirebaseManager.Callback<AuthResult> cb) {
        if (index >= roles.length || key == null || key.isEmpty()) {
            if (typed.contains("@")) {
                signInDirect(typed, password, null, cb);
            } else {
                cb.onError(AuthErrorCodes.IDENTIFIER_UNKNOWN);
            }
            return;
        }
        UserRole role = roles[index];
        fb.root().child(FirebaseSchema.LOGIN_INDEX).child(role.node).child(key)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        String authEmail = snapshot.getValue(String.class);
                        if (authEmail == null || authEmail.isEmpty()) {
                            tryRole(roles, index + 1, key, typed, password, cb);
                            return;
                        }
                        signInDirect(authEmail, password, role, cb);
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        cb.onError(AuthErrorCodes.fromDatabase(error));
                    }
                });
    }

    private void signInDirect(String email, String password, UserRole knownRole,
                               FirebaseManager.Callback<AuthResult> cb) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    String uid = user != null ? user.getUid() : null;
                    if (uid == null) {
                        cb.onError(AuthErrorCodes.GENERIC);
                        return;
                    }
                    if (knownRole != null) {
                        cachedRole = knownRole;
                        cb.onSuccess(new AuthResult(uid, knownRole));
                    } else {
                        resolveRole(uid, 0, cb);
                    }
                })
                .addOnFailureListener(e -> cb.onError(AuthErrorCodes.from(e)));
    }

    /** After a direct email sign-in, find which profile node this uid belongs to. */
    private void resolveRole(String uid, int index, FirebaseManager.Callback<AuthResult> cb) {
        UserRole[] roles = UserRole.values();
        if (index >= roles.length) {
            auth.signOut();
            cb.onError(AuthErrorCodes.USER_NOT_FOUND);
            return;
        }
        UserRole role = roles[index];
        fb.root().child(role.node).child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    cachedRole = role;
                    cb.onSuccess(new AuthResult(uid, role));
                } else {
                    resolveRole(uid, index + 1, cb);
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                if (error.getCode() == DatabaseError.PERMISSION_DENIED) {
                    resolveRole(uid, index + 1, cb);
                } else {
                    auth.signOut();
                    cb.onError(AuthErrorCodes.fromDatabase(error));
                }
            }
        });
    }

    /**
     * Looks the identifier up in the public login index. Real inboxes get a Firebase
     * password-reset email. Phone accounts ({@code phone@maduka.app}) cannot receive mail,
     * so the caller is told the hidden address and how a Super Admin resets it in the console.
     */
    public void requestPasswordReset(String identifier, FirebaseManager.Callback<PasswordReset> cb) {
        String key = LoginKeyUtil.sanitize(identifier);
        String typed = identifier == null ? "" : identifier.trim();
        lookupEmail(UserRole.values(), 0, key, new FirebaseManager.Callback<String>() {
            @Override
            public void onSuccess(String email) {
                String resolved = email;
                if ((resolved == null || resolved.isEmpty()) && LoginKeyUtil.isDeliverableEmail(typed)) {
                    resolved = typed;
                }
                if (resolved == null || resolved.isEmpty()) {
                    cb.onSuccess(PasswordReset.notFound());
                    return;
                }
                if (!LoginKeyUtil.isDeliverableEmail(resolved)) {
                    cb.onSuccess(PasswordReset.synthetic(resolved));
                    return;
                }
                String deliverable = resolved;
                auth.sendPasswordResetEmail(deliverable)
                        .addOnSuccessListener(v -> cb.onSuccess(PasswordReset.sent(LoginKeyUtil.maskEmail(deliverable))))
                        .addOnFailureListener(e -> cb.onError(AuthErrorCodes.from(e)));
            }

            @Override
            public void onError(String message) {
                cb.onError(message);
            }
        });
    }

    private void lookupEmail(UserRole[] roles, int index, String key, FirebaseManager.Callback<String> cb) {
        if (key == null || key.isEmpty() || index >= roles.length) {
            cb.onSuccess(null);
            return;
        }
        fb.root().child(FirebaseSchema.LOGIN_INDEX).child(roles[index].node).child(key)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        String email = snapshot.getValue(String.class);
                        if (email == null || email.isEmpty()) {
                            lookupEmail(roles, index + 1, key, cb);
                        } else {
                            cb.onSuccess(email);
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        cb.onError(AuthErrorCodes.fromDatabase(error));
                    }
                });
    }

    public void signOut() {
        auth.signOut();
        cachedRole = null;
    }

    /** Confirms the current password first, so a stale session reports a clear error instead of
     * failing inside {@code updatePassword} with no explanation of the current-password field. */
    public void changePassword(String currentPassword, String newPassword, FirebaseManager.Callback<Void> cb) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || user.getEmail() == null) {
            cb.onError(AuthErrorCodes.NOT_SIGNED_IN);
            return;
        }
        user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), currentPassword))
                .addOnSuccessListener(v -> user.updatePassword(newPassword)
                        .addOnSuccessListener(unused -> cb.onSuccess(null))
                        .addOnFailureListener(e -> cb.onError(AuthErrorCodes.from(e))))
                .addOnFailureListener(e -> cb.onError(AuthErrorCodes.from(e)));
    }

    public String currentUid() {
        return auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
    }

    public UserRole cachedRole() { return cachedRole; }
    public void setCachedRole(UserRole role) { this.cachedRole = role; }
}
