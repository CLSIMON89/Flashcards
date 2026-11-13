package com.example.flashcards;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
public class CreateDeckActivity extends AppCompatActivity {

    private RecyclerView rvCardList;
    private FloatingActionButton btnAddCard;
    private FloatingActionButton btnUndoDelete;
    private Button btnCancel;
    private Button btnSave;
    private CardAdapter cardAdapter;
    private EditText deckTitle;
    private static final int ADD_CARD_REQUEST = 1;

    private Deck tempDeck;
    private int index;



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_deck);

        //Handle Intent
        Intent myIntent = getIntent();

        // Preserve index of deck we are editing, if we are editing
        index = myIntent.getIntExtra("DECK_INDEX", -1);
        //initialize variables
        btnCancel = findViewById(R.id.btnCancel);
        rvCardList = findViewById(R.id.rvCardList);
        btnAddCard = findViewById(R.id.btnAddCard);
        btnUndoDelete = findViewById(R.id.btnUndoDelete);
        btnSave = findViewById(R.id.btnSave);
        deckTitle = findViewById(R.id.etxtDeckTitle);


        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            tempDeck = myIntent.getSerializableExtra("DECK", Deck.class);
            if(tempDeck == null){
                tempDeck = new Deck("", new ArrayList<>());
            }
        }

        cardAdapter = new CardAdapter(tempDeck.getFlashcards(), () -> {
            btnUndoDelete.setEnabled(true);
        });
        deckTitle.setText(tempDeck.getTitle());

        //close keyboard on done, don't trigger save
        deckTitle.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                return true;
            }
        });

        RecyclerView.LayoutManager layoutManager = new LinearLayoutManager(getApplicationContext());
        rvCardList.setLayoutManager(layoutManager);
        rvCardList.addItemDecoration(
                new DividerItemDecoration(this, LinearLayoutManager.VERTICAL));
        rvCardList.setAdapter(cardAdapter);






        //shows addcard dialog
        btnAddCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Dialog dialog = new Dialog(CreateDeckActivity.this);
                dialog.setContentView(R.layout.dialog_add_card);

                EditText etxtQuestion = dialog.findViewById(R.id.etxtQuestion);
                EditText etxtAnswer = dialog.findViewById(R.id.etxtAnswer);
                Button btnAdd = dialog.findViewById(R.id.btnAdd);

                btnAdd.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String frontText = etxtQuestion.getText().toString();
                        String backText = etxtAnswer.getText().toString();

                        if (frontText.trim().isEmpty() || backText.trim().isEmpty()) {
                            Toast.makeText(CreateDeckActivity.this, "Question and answer can't be empty", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        tempDeck.addFlashcard(new Flashcard(frontText,backText));
                        cardAdapter.notifyDataSetChanged();
                        dialog.dismiss();
                    }
                });
                dialog.show();
            }
        });

        btnUndoDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cardAdapter.undoDelete();
                btnUndoDelete.setEnabled(false);
            }
        });

        //back to mainact
        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
               setResult(Activity.RESULT_CANCELED);
               finish();
            }
        });

        //saves to created deck
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String title = deckTitle.getText().toString();
                if (title.trim().isEmpty()) {
                    Toast.makeText(CreateDeckActivity.this, "Please enter a deck title.", Toast.LENGTH_SHORT).show();
                } else if (tempDeck.getFlashcards().isEmpty()) {
                    new AlertDialog.Builder(CreateDeckActivity.this)
                            .setMessage("This deck has no cards. Would you like to add some first?")
                            .setPositiveButton("Add Cards", (dialog, which) -> dialog.dismiss())
                            .setNegativeButton("Save Anyway", (dialog, which) -> saveDeck(title))
                            .show();
                } else {
                    saveDeck(title);
                }
            }
        });

    }

    //dismiss keyboard and clear focus when tapping outside the title field
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            View focused = getCurrentFocus();
            if (focused instanceof EditText) {
                int[] location = new int[2];
                focused.getLocationOnScreen(location);
                float x = event.getRawX();
                float y = event.getRawY();
                if (x < location[0] || x > location[0] + focused.getWidth()
                        || y < location[1] || y > location[1] + focused.getHeight()) {
                    focused.clearFocus();
                    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    imm.hideSoftInputFromWindow(focused.getWindowToken(), 0);
                }
            }
        }
        return super.dispatchTouchEvent(event);
    }

    private void saveDeck(String title) {
        Deck newDeck = new Deck(title, tempDeck.getFlashcards());
        Toast.makeText(CreateDeckActivity.this, "Deck created successfully!", Toast.LENGTH_LONG).show();
        Intent data = new Intent();
        data.putExtra("NEW_DECK", newDeck);
        data.putExtra("DECK_INDEX", index);
        setResult(Activity.RESULT_OK, data);
        finish();
    }

}
