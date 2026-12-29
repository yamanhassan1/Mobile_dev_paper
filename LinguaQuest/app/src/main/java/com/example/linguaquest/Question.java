package com.example.linguaquest;
import java.util.List;

/** Model: Firestore maps each document onto this class through the setters/getters. */
public class Question {
    private String word, correctAnswer, category, difficulty;
    private List<String> options;
    public Question() {} // required by Firestore
    public Question(String w, List<String> o, String a, String c, String d) {
        word = w; options = o; correctAnswer = a; category = c; difficulty = d;
    }
    public String getWord() { return word; }
    public List<String> getOptions() { return options; }
    public String getCorrectAnswer() { return correctAnswer; }
    public String getCategory() { return category; }
    public String getDifficulty() { return difficulty; }
}
