package com.example.linguaquest;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

/** Singleton + Repository: the one place that knows the Firestore paths. */
public class Repository {
    private static Repository instance;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance(); // offline cache is on by default
    private Repository() {}
    public static synchronized Repository get() {
        if (instance == null) instance = new Repository();
        return instance;
    }
    public Query questions(String field, String value) {
        Query q = db.collection("questions");
        return field == null ? q : q.whereEqualTo(field, value);
    }
    public CollectionReference attempts() {
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        return db.collection("users").document(uid).collection("attempts");
    }
    /** Seeds 20 words. The word is the document id, so re-running makes no duplicates. */
    public com.google.android.gms.tasks.Task<Void> seed() {
        String[] rows = {
          "Abundant|Plentiful|Rare|Tiny|Empty|daily|easy", "Brave|Courageous|Lazy|Fearful|Quiet|daily|easy",
          "Rapid|Fast|Slow|Heavy|Late|daily|easy", "Assist|Help|Block|Ignore|Delay|daily|easy",
          "Ancient|Very old|Modern|Bright|Small|daily|easy", "Reluctant|Unwilling|Eager|Certain|Cheerful|daily|hard",
          "Meticulous|Very careful|Careless|Noisy|Generous|daily|hard", "Candid|Frank|Secretive|Sweet|Angry|daily|hard",
          "Frugal|Thrifty|Wasteful|Wealthy|Friendly|daily|hard", "Gregarious|Sociable|Shy|Greedy|Serious|daily|hard",
          "Analyze|Examine in detail|Destroy|Copy|Forget|academic|easy", "Evaluate|Judge the value|Hide|Decorate|Repeat|academic|easy",
          "Define|State the meaning|Argue|Erase|Guess|academic|easy", "Compare|Find similarities|Separate|Sell|Refuse|academic|easy",
          "Conclude|Decide from evidence|Begin|Doubt|Borrow|academic|easy", "Ambiguous|Unclear|Obvious|Ambitious|Friendly|academic|hard",
          "Empirical|Based on observation|Imaginary|Royal|Emotional|academic|hard", "Pragmatic|Practical|Idealistic|Dramatic|Careless|academic|hard",
          "Ubiquitous|Found everywhere|Unique|Hidden|Ancient|academic|hard", "Mitigate|Make less severe|Worsen|Migrate|Imitate|academic|hard"};
        WriteBatch batch = db.batch();
        for (String row : rows) {
            String[] p = row.split("\\|"); // word|answer|wrong|wrong|wrong|category|difficulty
            List<String> options = new ArrayList<>(Arrays.asList(p).subList(1, 5));
            batch.set(db.collection("questions").document(p[0]), new Question(p[0], options, p[1], p[5], p[6]));
        }
        return batch.commit();
    }
}
