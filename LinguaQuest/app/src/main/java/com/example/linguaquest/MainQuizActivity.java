package com.example.linguaquest;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.*;
import java.util.*;

public class MainQuizActivity extends AppCompatActivity {
    private final ArrayList<Question> questions = new ArrayList<>();
    private final ArrayList<String> wrongWords = new ArrayList<>();
    private int index, score;
    private Translator translator;
    private TextView progress, word, urdu;
    private RadioGroup group;
    private Button next, translate;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_quiz);
        progress = findViewById(R.id.progress); word = findViewById(R.id.word); urdu = findViewById(R.id.urdu);
        group = findViewById(R.id.options); next = findViewById(R.id.next); translate = findViewById(R.id.translate);
        translator = Translation.getClient(new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH).setTargetLanguage(TranslateLanguage.URDU).build());
        next.setEnabled(false); translate.setEnabled(false);
        next.setOnClickListener(v -> submit());
        translate.setOnClickListener(v -> translateWord());
        chooseQuiz();
    }
    private void chooseQuiz() {
        String[] labels = {"All", "daily", "academic", "easy", "hard"};
        new AlertDialog.Builder(this).setTitle("Choose a quiz").setCancelable(false)
            .setItems(labels, (d, i) -> load(i == 0 ? null : (i < 3 ? "category" : "difficulty"), labels[i]))
            .setNeutralButton("History", (d, i) -> history())
            .setNegativeButton("Sign out", (d, i) -> {
                FirebaseAuth.getInstance().signOut();
                startActivity(new Intent(this, LoginActivity.class)); finish();
            }).show();
    }
    private void load(String field, String value) {
        progress.setText("Loading...");
        Repository.get().questions(field, value).get()
            .addOnSuccessListener(this, snap -> {
                if (snap.isEmpty() && !snap.getMetadata().isFromCache()) { // first run: seed once
                    Repository.get().seed().addOnSuccessListener(x -> load(field, value))
                        .addOnFailureListener(e -> fail(e.getMessage()));
                    return;
                }
                List<Question> all = snap.toObjects(Question.class);
                if (all.size() < 10) { fail("Need 10 questions. Connect to the internet and retry."); return; }
                Collections.shuffle(all);
                questions.addAll(all.subList(0, 10));
                show();
            })
            .addOnFailureListener(this, e -> fail(e.getMessage()));
    }
    private void fail(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        chooseQuiz();
    }
    private void show() {
        Question q = questions.get(index);
        progress.setText("Question " + (index + 1) + " / 10");
        word.setText(q.getWord()); urdu.setText("");
        group.clearCheck();
        List<String> options = new ArrayList<>(q.getOptions());
        Collections.shuffle(options);
        for (int i = 0; i < 4; i++) ((RadioButton) group.getChildAt(i)).setText(options.get(i));
        next.setEnabled(true); translate.setEnabled(true);
        next.setText(index == 9 ? "Finish" : "Next");
    }
    private void translateWord() {
        final int asked = index;
        final String text = questions.get(index).getWord();
        translate.setEnabled(false);
        urdu.setText("Preparing Urdu model...");
        translator.downloadModelIfNeeded(new DownloadConditions.Builder().build())
            .onSuccessTask(x -> translator.translate(text))
            .addOnCompleteListener(this, task -> {
                if (asked != index) return; // user already moved on
                translate.setEnabled(true);
                urdu.setText(task.isSuccessful() ? task.getResult()
                        : "Translation unavailable. Connect once to download the model.");
            });
    }
    private void submit() {
        int id = group.getCheckedRadioButtonId();
        if (id == -1) { Toast.makeText(this, "Select an option", Toast.LENGTH_SHORT).show(); return; }
        Question q = questions.get(index);
        if (((RadioButton) findViewById(id)).getText().toString().equals(q.getCorrectAnswer())) score++;
        else wrongWords.add(q.getWord());
        if (++index < 10) show();
        else {
            startActivity(new Intent(this, ResultActivity.class)
                    .putExtra("score", score).putStringArrayListExtra("wrong", wrongWords));
            finish();
        }
    }
    private void history() {
        Repository.get().attempts().orderBy("timestamp", Query.Direction.DESCENDING).limit(10).get()
            .addOnSuccessListener(this, snap -> {
                StringBuilder s = new StringBuilder();
                for (DocumentSnapshot d : snap) s.append(new Date(d.getLong("timestamp")))
                        .append("\nScore: ").append(d.getLong("correct")).append("/10\n")
                        .append(d.getString("feedback")).append("\n\n");
                new AlertDialog.Builder(this).setTitle("Past attempts")
                        .setMessage(s.length() == 0 ? "No attempts yet" : s)
                        .setPositiveButton("Back", null)
                        .setOnDismissListener(x -> chooseQuiz()).show();
            })
            .addOnFailureListener(this, e -> fail(e.getMessage()));
    }
    @Override protected void onDestroy() { translator.close(); super.onDestroy(); }
}
