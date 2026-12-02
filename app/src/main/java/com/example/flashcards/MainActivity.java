package com.example.flashcards;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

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

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private ArrayList<Deck> deckList;
    private DecksAdapter adapter;
    private RecyclerView recyclerView;

    private SharedPreferences prefs;
    private SharedPreferences.Editor editor;
    private final Gson gson = new Gson();

    private final boolean useTestDecks = false;

    private static final int MAX_IMPORT_ERRORS_SHOWN = 20;
    // file I/O stays off the main thread: a cloud provider can block while it downloads
    private final ExecutorService importExecutor = Executors.newSingleThreadExecutor();
    private Button btnImportDeck;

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
                                addDeck(newDeck);
                            } else {
                                adapter.notifyDataSetChanged();
                            }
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

        // Import a .txt deck chosen in the system file picker
        ActivityResultLauncher<String[]> importLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(), this::importDeck);

        btnImportDeck = findViewById(R.id.btnImportDeck);
        btnImportDeck.setOnClickListener(v -> importLauncher.launch(new String[]{"text/plain"}));
    }

    // single save path for built and imported decks
    private void addDeck(Deck deck) {
        deckList.add(deck);
        editor.putString("deckList", gson.toJson(deckList));
        editor.commit();
        adapter.notifyDataSetChanged();
    }

    private void importDeck(Uri uri) {
        if (uri == null) {
            return; // picker cancelled
        }
        btnImportDeck.setEnabled(false);
        importExecutor.execute(() -> {
            Deck deck = null;
            String error;
            try {
                DeckTextParser.Result result = readDeck(uri);
                if (result.isOk()) {
                    deck = result.getDeck();
                    error = null;
                } else {
                    error = formatImportErrors(result.getErrors());
                }
            } catch (DeckImportException e) {
                error = getString(e.getReason() == DeckImportException.Reason.TOO_LARGE
                        ? R.string.import_error_too_large : R.string.import_error_not_text);
            } catch (IOException | RuntimeException e) {
                // third-party providers throw assorted runtime exceptions
                error = getString(R.string.import_error_unreadable);
            }
            final Deck imported = deck;
            final String message = error;
            runOnUiThread(() -> finishImport(imported, message));
        });
    }

    // runs on importExecutor
    private DeckTextParser.Result readDeck(Uri uri) throws IOException, DeckImportException {
        String text;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new IOException("provider returned no stream");
            }
            text = DeckTextReader.read(in);
        }
        return DeckTextParser.parse(DeckTextParser.titleFromFileName(queryDisplayName(uri)), text);
    }

    private String formatImportErrors(List<String> errors) {
        StringBuilder message = new StringBuilder();
        int shown = Math.min(errors.size(), MAX_IMPORT_ERRORS_SHOWN);
        for (int i = 0; i < shown; i++) {
            message.append(errors.get(i)).append('\n');
        }
        if (errors.size() > shown) {
            message.append(getString(R.string.import_more_errors, errors.size() - shown));
        }
        return message.toString().trim();
    }

    private void finishImport(Deck deck, String error) {
        // a destroyed activity holds a stale deckList; saving it could drop newer decks
        if (isFinishing() || isDestroyed()) {
            return;
        }
        btnImportDeck.setEnabled(true);
        if (error != null) {
            showImportError(error);
            return;
        }
        addDeck(deck);
        Toast.makeText(this, getResources().getQuantityString(R.plurals.import_success,
                deck.getDeckSize(), deck.getTitle(), deck.getDeckSize()), Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        importExecutor.shutdown();
        super.onDestroy();
    }

    private String queryDisplayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getString(0);
            }
        } catch (RuntimeException e) {
            // fall through to the fallback title
        }
        return null;
    }

    private void showImportError(String message) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.import_failed_title)
                .setMessage(message)
                .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
                .show();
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

