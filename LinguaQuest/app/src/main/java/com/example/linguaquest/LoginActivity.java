package com.example.linguaquest;
import android.content.Intent;
import android.os.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.credentials.*;
import androidx.credentials.exceptions.GetCredentialException;
import com.google.android.libraries.identity.googleid.*;
import com.google.firebase.auth.*;

public class LoginActivity extends AppCompatActivity {
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private EditText email, password;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_login);
        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        findViewById(R.id.login).setOnClickListener(v -> emailAuth(false));
        findViewById(R.id.register).setOnClickListener(v -> emailAuth(true));
        findViewById(R.id.google).setOnClickListener(v -> googleSignIn());
        findViewById(R.id.forgot).setOnClickListener(v -> resetPassword());
    }
    private void emailAuth(boolean create) {
        String e = email.getText().toString().trim(), p = password.getText().toString();
        if (e.isEmpty() || p.length() < 6) { toast("Enter email and a 6+ character password"); return; }
        (create ? auth.createUserWithEmailAndPassword(e, p) : auth.signInWithEmailAndPassword(e, p))
            .addOnCompleteListener(this, task -> {
                if (task.isSuccessful()) openQuiz();
                else toast(task.getException().getMessage());
            });
    }
    private void resetPassword() {
        String e = email.getText().toString().trim();
        if (e.isEmpty()) { email.setError("Enter your email first"); return; }
        auth.sendPasswordResetEmail(e)
            .addOnSuccessListener(x -> toast("If an account exists, a reset email was sent"))
            .addOnFailureListener(ex -> toast(ex.getMessage()));
    }
    private void googleSignIn() {
        GetGoogleIdOption option = new GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(getString(R.string.default_web_client_id)) // from google-services.json
                .build();
        GetCredentialRequest request = new GetCredentialRequest.Builder().addCredentialOption(option).build();
        CredentialManager.create(this).getCredentialAsync(this, request, new CancellationSignal(),
            ContextCompat.getMainExecutor(this),
            new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                @Override public void onResult(GetCredentialResponse response) {
                    Credential c = response.getCredential();
                    if (c instanceof CustomCredential && c.getType().equals(
                            GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)) {
                        String token = GoogleIdTokenCredential.createFrom(c.getData()).getIdToken();
                        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                            .addOnSuccessListener(r -> openQuiz())
                            .addOnFailureListener(ex -> toast(ex.getMessage()));
                    } else toast("Unsupported credential");
                }
                @Override public void onError(GetCredentialException ex) { toast("Google sign-in: " + ex.getMessage()); }
            });
    }
    private void openQuiz() { startActivity(new Intent(this, MainQuizActivity.class)); finish(); }
    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }
}
