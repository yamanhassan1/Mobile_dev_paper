package com.example.linguaquest;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.firestore.DocumentReference;
import java.util.*;

public class ResultActivity extends AppCompatActivity {
    private ArrayList<String> wrong;
    private DocumentReference attempt;
    private ProgressBar loading;
    private TextView feedback;
    private Button retry;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_result);
        loading = findViewById(R.id.loading); feedback = findViewById(R.id.feedback); retry = findViewById(R.id.retry);
        int score = getIntent().getIntExtra("score", 0);
        wrong = getIntent().getStringArrayListExtra("wrong");
        ((TextView) findViewById(R.id.summary)).setText(
                "Correct: " + score + "\nWrong: " + (10 - score) + "\nPercentage: " + score * 10 + "%");

        attempt = Repository.get().attempts().document(); // one id per attempt
        Map<String, Object> data = new HashMap<>();
        data.put("correct", score); data.put("wrong", 10 - score); data.put("percentage", score * 10);
        data.put("timestamp", System.currentTimeMillis()); data.put("wrongWords", wrong);
        data.put("feedback", "AI feedback not generated");
        attempt.set(data).addOnFailureListener(e -> toast("Save failed: " + e.getMessage()));

        retry.setOnClickListener(v -> coach());
        findViewById(R.id.again).setOnClickListener(v -> {
            startActivity(new Intent(this, MainQuizActivity.class)); finish();
        });
        if (wrong.isEmpty()) {
            save("Perfect score! Nothing to revise.");
            loading.setVisibility(View.GONE); retry.setVisibility(View.GONE);
        } else coach();
    }
    private void coach() {
        loading.setVisibility(View.VISIBLE); retry.setVisibility(View.GONE);
        feedback.setText("Your AI Study Coach is thinking...");
        AiCoach.ask(wrong, new AiCoach.Listener() {
            @Override public void onSuccess(String text) {
                runOnUiThread(() -> { save(text); loading.setVisibility(View.GONE); });
            }
            @Override public void onFailure(String reason) {
                runOnUiThread(() -> {
                    loading.setVisibility(View.GONE); retry.setVisibility(View.VISIBLE);
                    feedback.setText(reason + ". Revise these words: " + String.join(", ", wrong));
                });
            }
        });
    }
    private void save(String text) {
        feedback.setText(text);
        attempt.update("feedback", text).addOnFailureListener(e -> toast("Feedback not saved"));
    }
    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }
}
