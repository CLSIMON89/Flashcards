package com.example.flashcards;

import android.animation.Animator;
import android.animation.AnimatorInflater;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.IntentCompat;

public class ViewDeckActivity extends AppCompatActivity {

    private AnimatorSet front_anim;
    private AnimatorSet back_anim;
    private AnimatorSet front_anim_left;
    private AnimatorSet back_anim_left;
    private CardView cardFront;
    private CardView cardBack;
    private TextView txtQuestionContents;
    private TextView txtAnswerContents;
    private TextView txtQuestionLabel;
    private ImageButton btnBack;
    private ImageButton btnForward;
    private ImageButton btnCancel;
    private boolean isFront = true;
    private int currentCard = 0;
    private Deck myDeck = new Deck();
    private float touchDownY = 0;
    private static final float SWIPE_THRESHOLD = 100;


    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_card);

        Intent myIntent = getIntent();

        myDeck = IntentCompat.getSerializableExtra(myIntent, "DECK", Deck.class);
        //nothing to show — bail out before any card lookup
        if (myDeck == null || myDeck.getDeckSize() == 0) {
            Toast.makeText(this, "This deck has no cards yet.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        //restore card position on rotation
        if (savedInstanceState != null) {
            currentCard = savedInstanceState.getInt("currentCard", 0);
        }

        cardFront = findViewById(R.id.cardFront);
        cardBack = findViewById(R.id.cardBack);
        cardFront.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        touchDownY = event.getRawY();
                        break;

                    case MotionEvent.ACTION_UP:
                        float dy = event.getRawY() - touchDownY;
                        if (Math.abs(dy) > SWIPE_THRESHOLD) {
                            //swipe up/down — navigate cards
                            navigateCard(dy < 0);
                        } else {
                            //tap — flip card
                            boolean tapRight = event.getRawX() > getResources().getDisplayMetrics().widthPixels / 2f;
                            AnimatorSet chosenFront = tapRight ? front_anim : front_anim_left;
                            AnimatorSet chosenBack  = tapRight ? back_anim  : back_anim_left;
                            if (isFront) {
                                chosenFront.setTarget(cardFront);
                                chosenBack.setTarget(cardBack);
                                isFront = false;
                            } else {
                                chosenFront.setTarget(cardBack);
                                chosenBack.setTarget(cardFront);
                                isFront = true;
                            }
                            chosenFront.start();
                            chosenBack.start();
                        }
                        break;
                }
                v.performClick();
                return true;
            }
        });

        txtQuestionContents = findViewById(R.id.txtQuestionContents);
        txtAnswerContents = findViewById(R.id.txtAnswerContents);
        txtQuestionLabel = findViewById(R.id.txtQuestionLabel);

        btnBack = findViewById(R.id.btnPrevious);
        btnForward = findViewById(R.id.btnNext);

        txtQuestionContents.setText(myDeck.getFlashcards().get(currentCard).getFrontText());
        txtAnswerContents.setText(myDeck.getFlashcards().get(currentCard).getBackText());
        txtQuestionLabel.setText(String.format("Question (%d / %d)", currentCard+1, myDeck.getDeckSize()));

        front_anim = (AnimatorSet) AnimatorInflater.loadAnimator(getApplicationContext(),R.animator.front_animator);
        back_anim = (AnimatorSet) AnimatorInflater.loadAnimator(getApplicationContext(),R.animator.back_animator);
        front_anim_left = (AnimatorSet) AnimatorInflater.loadAnimator(getApplicationContext(),R.animator.front_animator_left);
        back_anim_left = (AnimatorSet) AnimatorInflater.loadAnimator(getApplicationContext(),R.animator.back_animator_left);


        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                navigateCard(false);
            }
        });
        btnForward.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                navigateCard(true);
            }
        });

        btnCancel = findViewById(R.id.btnQuit);

        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
//                Intent intent = new Intent(ViewDeckActivity.this, MainActivity.class);
//                startActivity(intent);
                finish();
            }
        });

    }


    private void navigateCard(boolean forward) {
        float screenHeight = getResources().getDisplayMetrics().heightPixels;
        float slideOut = forward ? -screenHeight : screenHeight;
        float slideIn  = forward ?  screenHeight : -screenHeight;

        View outgoing = isFront ? cardFront : cardBack;

        outgoing.animate()
                .translationY(slideOut)
                .setDuration(250)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        //advance index
                        if (forward) {
                            currentCard = currentCard != myDeck.getDeckSize() - 1 ? currentCard + 1 : 0;
                        } else {
                            currentCard = currentCard != 0 ? currentCard - 1 : myDeck.getDeckSize() - 1;
                        }

                        //update content
                        txtQuestionContents.setText(myDeck.getFlashcards().get(currentCard).getFrontText());
                        txtAnswerContents.setText(myDeck.getFlashcards().get(currentCard).getBackText());
                        txtQuestionLabel.setText(String.format("Question (%d / %d)", currentCard+1, myDeck.getDeckSize()));

                        //reset flip state and card transforms
                        isFront = true;
                        cardFront.setRotationY(0);
                        cardFront.setAlpha(1f);
                        cardBack.setRotationY(0);
                        cardBack.setAlpha(0f);
                        cardBack.setTranslationY(0);
                        outgoing.setTranslationY(0);

                        //position cardFront off the opposite side then slide in
                        cardFront.setTranslationY(slideIn);
                        cardFront.animate()
                                .translationY(0)
                                .setDuration(250)
                                .setListener(null)
                                .start();
                    }
                })
                .start();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("currentCard", currentCard);
    }

    //dialog pop up for about
    private void showAboutDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("About").setMessage("App Created by Chandra Simon 2024")
                .setPositiveButton("Ok", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void showSettingsDialog(){
        //popup with preference options
        Dialog dialog = new Dialog(ViewDeckActivity.this);
        dialog.setContentView(R.layout.dialog_slide_prefs);
        Button btnSaveSetting = dialog.findViewById(R.id.btnSaveSetting);
        Button btnCancelSettings = dialog.findViewById(R.id.btnCancelSettings);
        Switch swLoop = dialog.findViewById(R.id.swLoop);
        Switch swShuffle = dialog.findViewById(R.id.swShuffle);
        EditText etxtSecondsPerSide = dialog.findViewById(R.id.etxtSecondsPerSide);

        btnSaveSetting.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                //save seconds per card
                //set shuffle t/f
                //set loop t/f
                dialog.dismiss();
            }
        });
        btnCancelSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        dialog.show();
    }

}
