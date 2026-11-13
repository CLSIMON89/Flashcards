package com.example.flashcards;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Deck
        implements Serializable, Comparable<Deck>{
    //create an array of flashcards to be added to a deck
    private ArrayList<Flashcard> flashcards = new ArrayList<>();
    private String title = "";
    private Integer deckId;

    //constructor
    public Deck() {}

    public Deck(String t){
        this.title = t;
    }

    public Deck(String t, ArrayList<Flashcard> fList){
        this.title = t;
        this.flashcards = fList;
    }
    //add card
    public void addFlashcard(Flashcard flashcard) {
        flashcards.add(flashcard);
    }

    //remove card
    public void removeFlashcard(Flashcard flashcard) {
        flashcards.remove(flashcard);
    }

    //getter
    public ArrayList<Flashcard> getFlashcards() {
        return flashcards;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getDeckId() {
        return deckId;
    }

    public void setDeckId(Integer deckId) {
        this.deckId = deckId;
    }

    public int getDeckSize(){
        return this.flashcards.size();
    }
    public Deck(int id, ArrayList<Flashcard> flashcards){
        this.deckId = id;
        this.flashcards = flashcards;
    }

    @Override
    public int compareTo(Deck d2) {
        if(this.title.compareTo(d2.title) == 0)
            return 0;
        else if (this.title.compareTo(d2.title) > 0)
            return 1;
        else
            return -1;
    }
}