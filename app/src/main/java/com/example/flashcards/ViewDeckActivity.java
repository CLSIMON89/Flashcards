package com.example.flashcards;

import android.animation.Animator;
import android.animation.AnimatorInflater;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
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
    private ImageButton btnPlay;
    private ImageButton btnCancel;
    private boolean isFront = true;
    private int currentCard = 0;
    private Deck myDeck = new Deck();
    private float touchDownX = 0;
    private static final float SWIPE_THRESHOLD = 100;

    //autoplay: each side stays up 2s + 0.5s per word, then flip / slide to next card
    private final Handler autoHandler = new Handler(Looper.getMainLooper());
    private final Runnable autoStep = this::autoStep;
    private boolean playing = false;
    private static final long FLIP_MS = 1000;  //matches front_animator duration
    private static final long SLIDE_MS = 500;  //slide out + slide in


    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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
                        touchDownX = event.getRawX();
                        break;

                    case MotionEvent.ACTION_UP:
                        //touching the card takes over from autoplay
                        stopAutoplay();
                        float dx = event.getRawX() - touchDownX;
                        if (Math.abs(dx) > SWIPE_THRESHOLD) {
                            //swipe left = next, swipe right = previous
                            navigateCard(dx < 0);
                        } else {
                            //tap — flip card
                            flipCard(event.getRawX() > getResources().getDisplayMetrics().widthPixels / 2f);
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

        btnPlay = findViewById(R.id.btnPlay);

        txtQuestionContents.setText(myDeck.getFlashcards().get(currentCard).getFrontText());
        txtAnswerContents.setText(myDeck.getFlashcards().get(currentCard).getBackText());
        txtQuestionLabel.setText(String.format("Question (%d / %d)", currentCard+1, myDeck.getDeckSize()));

        front_anim = (AnimatorSet) AnimatorInflater.loadAnimator(getApplicationContext(),R.animator.front_animator);
        back_anim = (AnimatorSet) AnimatorInflater.loadAnimator(getApplicationContext(),R.animator.back_animator);
        front_anim_left = (AnimatorSet) AnimatorInflater.loadAnimator(getApplicationContext(),R.animator.front_animator_left);
        back_anim_left = (AnimatorSet) AnimatorInflater.loadAnimator(getApplicationContext(),R.animator.back_animator_left);


        btnPlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (playing) {
                    stopAutoplay();
                } else {
                    startAutoplay();
                }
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

        //keep autoplay going through a rotation
        if (savedInstanceState != null && savedInstanceState.getBoolean("playing", false)) {
            startAutoplay();
        }
    }

    private void flipCard(boolean toRight) {
        AnimatorSet chosenFront = toRight ? front_anim : front_anim_left;
        AnimatorSet chosenBack  = toRight ? back_anim  : back_anim_left;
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

    //how long a side stays up: 2s + 0.5s per word
    private long sideMillis(String text) {
        String trimmed = text == null ? "" : text.trim();
        int words = trimmed.isEmpty() ? 0 : trimmed.split("\\s+").length;
        return 2000 + 500L * words;
    }

    private Flashcard card(int index) {
        return myDeck.getFlashcards().get(index);
    }

    private void startAutoplay() {
        playing = true;
        btnPlay.setImageResource(android.R.drawable.ic_media_pause);
        autoHandler.removeCallbacks(autoStep);
        if (!isFront && currentCard == myDeck.getDeckSize() - 1) {
            //finished the deck last time, start over from card 1
            navigateCard(true);
            autoHandler.postDelayed(autoStep, SLIDE_MS + sideMillis(card(0).getFrontText()));
        } else {
            Flashcard c = card(currentCard);
            autoHandler.postDelayed(autoStep, sideMillis(isFront ? c.getFrontText() : c.getBackText()));
        }
    }

    private void stopAutoplay() {
        playing = false;
        autoHandler.removeCallbacks(autoStep);
        btnPlay.setImageResource(android.R.drawable.ic_media_play);
    }

    private void autoStep() {
        if (isFront) {
            flipCard(true);
            autoHandler.postDelayed(autoStep, FLIP_MS + sideMillis(card(currentCard).getBackText()));
        } else if (currentCard == myDeck.getDeckSize() - 1) {
            //end of deck, stop on the last answer
            stopAutoplay();
        } else {
            int next = currentCard + 1;
            navigateCard(true);
            autoHandler.postDelayed(autoStep, SLIDE_MS + sideMillis(card(next).getFrontText()));
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        //don't tick while off screen; playing flag stays so it resumes
        autoHandler.removeCallbacks(autoStep);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (playing) {
            startAutoplay();
        }
    }

    private void navigateCard(boolean forward) {
        float screenWidth = getResources().getDisplayMetrics().widthPixels;
        float slideOut = forward ? -screenWidth : screenWidth;
        float slideIn  = forward ?  screenWidth : -screenWidth;

        View outgoing = isFront ? cardFront : cardBack;

        outgoing.animate()
                .translationX(slideOut)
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
                        cardBack.setTranslationX(0);
                        outgoing.setTranslationX(0);

                        //position cardFront off the opposite side then slide in
                        cardFront.setTranslationX(slideIn);
                        cardFront.animate()
                                .translationX(0)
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
        outState.putBoolean("playing", playing);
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
