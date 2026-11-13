package com.example.flashcards;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.ActivityResultRegistry;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.IntentCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class DecksAdapter extends RecyclerView.Adapter<DecksAdapter.ListItemHolder> {

    private final ArrayList<Deck> deckList;
    private final ActivityResultRegistry registry;
    private ActivityResultLauncher<Intent> launcher;
    private final Runnable saveDecks;

    public DecksAdapter(ArrayList<Deck> decks, ActivityResultRegistry r, Runnable saveDecks){
        this.deckList = decks;
        this.registry = r;
        this.saveDecks = saveDecks;
        this.launcher = r.register("editDeck",
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {
                        if (result.getResultCode() == Activity.RESULT_OK) {
                            Intent data = result.getData();
                            Deck editedDeck = data == null ? null
                                    : IntentCompat.getSerializableExtra(data, "NEW_DECK", Deck.class);
                            int index = data == null ? -1 : data.getIntExtra("DECK_INDEX", -1);
                            if (editedDeck != null && index >= 0 && index < deckList.size()) {
                                deckList.set(index, editedDeck);
                            }
                            saveDecks.run();
                            DecksAdapter.this.notifyDataSetChanged();
                        }
                    }
                });
    }

    @NonNull
    @Override
    public DecksAdapter.ListItemHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.recycler_view_item_1, parent, false);
        return new ListItemHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull DecksAdapter.ListItemHolder holder, int position) {

        holder.ivDeck.setImageResource(R.drawable.decks);

        holder.txtDeckTitle.setText(deckList.get(position).getTitle());

        //empty decks can be saved as drafts but not played
        boolean hasCards = deckList.get(position).getDeckSize() > 0;
        holder.btnRunDeck.setEnabled(hasCards);
        holder.btnRunDeck.setAlpha(hasCards ? 1f : 0.4f);

        holder.btnRunDeck.setOnClickListener(v -> {
            //read position at click time — rows shift after a delete without rebinding
            int pos = holder.getAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return;
            Intent intent = new Intent(v.getContext(), ViewDeckActivity.class);
            intent.putExtra("DECK", deckList.get(pos));
            v.getContext().startActivity(intent);
        });

        holder.btnEditDeck.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int pos = holder.getAdapterPosition();

                Dialog dialog = new Dialog(v.getContext());
                dialog.setContentView(R.layout.dialog_deck_options);

                Button btnEditDeckOption = dialog.findViewById(R.id.btnEditDeckOption);
                Button btnDeleteDeckOption = dialog.findViewById(R.id.btnDeleteDeckOption);

                btnEditDeckOption.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(v.getContext(), CreateDeckActivity.class);
                        intent.putExtra("DECK", deckList.get(pos));
                        intent.putExtra("DECK_INDEX", pos);
                        launcher.launch(intent);
                        dialog.dismiss();
                    }
                });

                btnDeleteDeckOption.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        deckList.remove(pos);
                        saveDecks.run();
                        DecksAdapter.this.notifyItemRemoved(pos);
                        dialog.dismiss();
                    }
                });

                dialog.show();
            }
        });

    }

    @Override
    public int getItemCount() {
        return deckList.size();
    }

    public class ListItemHolder extends
            RecyclerView.ViewHolder{

        public ImageView ivDeck;
        public TextView txtDeckTitle;

        public ImageButton btnRunDeck;
        public ImageButton btnEditDeck;

        public ListItemHolder(@NonNull View itemView) {
            super(itemView);

            ivDeck = itemView.findViewById(R.id.ivDeck);
            txtDeckTitle = itemView.findViewById(R.id.txtDeckTitle);
            btnRunDeck = itemView.findViewById(R.id.btnRunDeck);
            btnEditDeck = itemView.findViewById(R.id.btnEditDeck);
        }
    }
}
