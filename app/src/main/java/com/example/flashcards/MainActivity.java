package com.example.flashcards;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.IntentCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private ArrayList<Deck> deckList;
    private DecksAdapter adapter;
    private RecyclerView recyclerView;

    private SharedPreferences prefs;
    private SharedPreferences.Editor editor;
    private final Gson gson = new Gson();

    private final boolean useTestDecks = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        this.prefs = getSharedPreferences("ProjectFlashCard", MODE_PRIVATE);
        this.editor = prefs.edit();

        // set recyclerView
        recyclerView = findViewById(R.id.rvDecks);
        // create empty deck list
        deckList = new ArrayList<>();
        // create adapter for decks
        adapter = new DecksAdapter(deckList, this.getActivityResultRegistry(), () -> {
            editor.putString("deckList", gson.toJson(deckList));
            editor.commit();
        });
        // Set layout manager
        int spanCount = 5; // Number of columns in the grid
        RecyclerView.LayoutManager layoutManager = new LinearLayoutManager(getApplicationContext());
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);

        Button btnCreateDeck = findViewById(R.id.btnCreateDeck);

        fetchDecks(useTestDecks);

        ActivityResultLauncher<Intent> someActivityResultLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {

                        if (result.getResultCode() == Activity.RESULT_OK) {
                            Intent data = result.getData();
                            Deck newDeck = data == null ? null
                                    : IntentCompat.getSerializableExtra(data, "NEW_DECK", Deck.class);
                            if (newDeck != null) {
                                deckList.add(newDeck);
                                editor.putString("deckList", gson.toJson(deckList));
                                editor.commit();
                            }
                            adapter.notifyDataSetChanged();
                        }

                    }
                });

        // Set click listener for btnCreateDeck
        btnCreateDeck.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Switch to CreateDeckActivity
                Intent intent = new Intent(MainActivity.this, CreateDeckActivity.class);
                //Launch activity to get result
                someActivityResultLauncher.launch(intent);
            }
        });
    }

    private void fetchDecks(boolean useTestDecks){

        if(useTestDecks){
            deckList.addAll(generateTestDecks());
        }
        else {
            //Load Prefs

            //Deserialize json to get list of users

            String jsonDeckList = prefs.getString("deckList", "");

            if(!jsonDeckList.isEmpty()){

                deckList.addAll(gson.fromJson(jsonDeckList,
                        new TypeToken<ArrayList<Deck>>() {
                        }.getType()));
                if(deckList.size() > 1){
                    Collections.sort(deckList);
                }
            }
        }
        adapter.notifyDataSetChanged();
        //updateVisible();
    }

    private ArrayList<Deck> generateTestDecks(){

        ArrayList<Deck> testDecks = new ArrayList<>();
        Flashcard[] oneliners = {
                new Flashcard("Did you hear they arrested the devil?",
                        "Yeah, they got him on possession."),
                new Flashcard("What did one DNA say to the other DNA?",
                        "Do these genes make me look fat?"),
                new Flashcard("What do you get when you cross a polar bear with a seal?",
                        "A polar bear."),
                new Flashcard("Why can't you trust an atom?",
                        "Because they make up literally everything"),
                new Flashcard("What do you call a hippie's wife?",
                        "Mississippi"),
                new Flashcard("Why is it hard to explain puns to kleptomaniacs?",
                        "Because they always take things literally")};

        Flashcard[] knockknock = {
                new Flashcard("Knock, Knock",
                        "Who's there?"),
                new Flashcard("Little old lady",
                        "Little old lady who"),
                new Flashcard("Oh wow, I didn't know you could yodel",
                        "..."),
                new Flashcard("Knock, Knock",
                        "who's there?"),
                new Flashcard("Aah...",
                        "Aah who?"),
                new Flashcard("Werewolves of London",
                        "... i hate this...")};

        Flashcard[] chicken = {
                new Flashcard("Why did the chicken cross the road?",
                        "Because the road betrayed the chicken, many years ago"),
                new Flashcard("Why did the worm cross the road?",
                        "It was stuck to the chicken's foot"),
                new Flashcard("Why did the dinosaur cross the road?",
                        "Chickens hadn't evolved yet"),
                new Flashcard("Why did the pidgeon cross the road?",
                        "It was the chicken's day off")};


        testDecks.add(new Deck("One Liners",new ArrayList<>(Arrays.asList(oneliners))));
        testDecks.add(new Deck("Knock Knock Jokes",new ArrayList<>(Arrays.asList(knockknock))));
        testDecks.add(new Deck("Chicken Jokes",new ArrayList<>(Arrays.asList(chicken))));

        return(testDecks);
    }

    private void updateVisible(){
        recyclerView = findViewById(R.id.rvDecks);
        //if no decks made, show no decks msg
        if (deckList.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            findViewById(R.id.tvNoDecksMessage).setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            findViewById(R.id.tvNoDecksMessage).setVisibility(View.GONE);
        }
    }

//    @Override
//    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
//        super.onActivityResult(requestCode, resultCode, data);
//        if (resultCode == Activity.RESULT_OK && data != null && data.hasExtra("newDeck")) {
//            Deck newDeck = (Deck) data.getSerializableExtra("newDeck");
//            deckList.add(newDeck);
//            adapter.notifyDataSetChanged();
//        }
//    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.txtAbout) {
            // Handle about menu item click here
            showAboutDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    //dialog pop up for about
    private void showAboutDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("About").setMessage("App Created by Chandra Simon 2024")
                .setPositiveButton("Ok", (dialog, which) -> dialog.dismiss())
                .show();
    }
}

