package com.example.flashcards;

import androidx.annotation.NonNull;

import java.io.Serializable;

public class Flashcard implements Serializable {
    private String frontText;
    private String backText;

    //constructors
    public Flashcard() {}

    public Flashcard(String frontText, String backText) {
        this.backText = backText;
        this.frontText = frontText;
    }

    //getters and setters
    public String getBackText() {
        return backText;
    }

    public void setBackText(String backText) {
        this.backText = backText;
    }

    public String getFrontText() {
        return frontText;
    }

    public void setFrontText(String frontText) {
        this.frontText = frontText;
    }

    @Override
    @NonNull
    public String toString(){
        return ("Q: " + frontText +"\nA: " + backText + "\n");
    }
}

