package com.example.flashcards;

import android.app.Dialog;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class CardAdapter extends RecyclerView.Adapter<CardAdapter.ListItemHolder> {

    private final ArrayList<Flashcard> flashcardList;
    private Flashcard lastDeleted = null;
    private int lastDeletedPos = -1;
    private final Runnable onCardDeleted;

    public CardAdapter(ArrayList<Flashcard> cards, Runnable onCardDeleted){
        this.flashcardList = cards;
        this.onCardDeleted = onCardDeleted;
    }

    public void undoDelete() {
        if (lastDeleted != null && lastDeletedPos >= 0) {
            flashcardList.add(lastDeletedPos, lastDeleted);
            notifyItemInserted(lastDeletedPos);
            lastDeleted = null;
            lastDeletedPos = -1;
        }
    }

    public boolean canUndo() {
        return lastDeleted != null;
    }

    @NonNull
    @Override
    public CardAdapter.ListItemHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_flashcard, parent, false);
        return new ListItemHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull CardAdapter.ListItemHolder holder, int position) {
        holder.tvFrontText.setText(flashcardList.get(position).getFrontText());
        holder.tvBackText.setText(flashcardList.get(position).getBackText());

        holder.btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int pos = holder.getAdapterPosition();
                if (pos != RecyclerView.NO_ID) {
                    lastDeleted = flashcardList.get(pos);
                    lastDeletedPos = pos;
                    flashcardList.remove(pos);
                    CardAdapter.this.notifyItemRemoved(pos);
                    onCardDeleted.run();
                }
            }
        });

        holder.btnEdit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int pos = holder.getAdapterPosition();

                Dialog dialog = new Dialog(v.getContext());
                dialog.setContentView(R.layout.dialog_add_card);

                EditText etxtQuestion = dialog.findViewById(R.id.etxtQuestion);
                EditText etxtAnswer = dialog.findViewById(R.id.etxtAnswer);
                Button btnAdd = dialog.findViewById(R.id.btnAdd);

                etxtQuestion.setText(flashcardList.get(pos).getFrontText());
                etxtAnswer.setText(flashcardList.get(pos).getBackText());

                btnAdd.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String frontText = etxtQuestion.getText().toString();
                        String backText = etxtAnswer.getText().toString();

                        if (frontText.trim().isEmpty() || backText.trim().isEmpty()) {
                            Toast.makeText(v.getContext(), "Question and answer can't be empty", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        flashcardList.set(pos, new Flashcard(frontText,backText));
                        CardAdapter.this.notifyDataSetChanged();
                        dialog.dismiss();
                    }
                });
                dialog.show();
            }
        });

        holder.btnPopUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Log.d("TODO", "Implement popup Card Contents");
            }
        });
    }

    @Override
    public int getItemCount() {
        return flashcardList.size();
    }


    public class ListItemHolder extends
        RecyclerView.ViewHolder{
        TextView tvFrontText;
        TextView tvBackText;

        ImageButton btnPopUp;
        ImageButton btnEdit;
        ImageButton btnDelete;

        public ListItemHolder(@NonNull View itemView) {
            super(itemView);
            tvFrontText = itemView.findViewById(R.id.tvFrontText);
            tvBackText = itemView.findViewById(R.id.tvBackText);
            btnPopUp = itemView.findViewById(R.id.btnPopUp);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
