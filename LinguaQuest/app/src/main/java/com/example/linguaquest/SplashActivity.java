package com.example.linguaquest;
import android.content.Intent;
import android.os.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;

public class SplashActivity extends AppCompatActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable next = () -> {
        boolean loggedIn = FirebaseAuth.getInstance().getCurrentUser() != null;
        startActivity(new Intent(this, loggedIn ? MainQuizActivity.class : LoginActivity.class));
        finish(); // Back must not return to the splash
    };
    @Override protected void onCreate(Bundle b) { super.onCreate(b); setContentView(R.layout.activity_splash); }
    @Override protected void onStart() { super.onStart(); handler.postDelayed(next, 2500); }
    @Override protected void onStop() { handler.removeCallbacks(next); super.onStop(); }
}
