package com.example.uniquemessage;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/** Bottom sheet shown on long-pressing a message: "Explain Message" / "Read Aloud" / "Translate" */
public class MessageActionsBottomSheet extends BottomSheetDialogFragment {

    public interface Listener {
        void onExplain();
        void onTranslate();
        void onMoveToBin();
        void onRestoreToImportant();
    }

    private Listener listener;
    private String currentClassification = Message.CLASSIFICATION_IMPORTANT;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setCurrentClassification(String classification) {
        this.currentClassification = classification;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (listener == null && context instanceof Listener) {
            listener = (Listener) context;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.bottom_sheet_message_actions, container, false);

        View rowExplain = v.findViewById(R.id.rowExplain);
        if (rowExplain != null) {
            rowExplain.setOnClickListener(view -> {
                if (listener != null) listener.onExplain();
                dismiss();
            });
        }

        View rowTranslate = v.findViewById(R.id.rowTranslate);
        if (rowTranslate != null) {
            rowTranslate.setOnClickListener(view -> {
                if (listener != null) listener.onTranslate();
                dismiss();
            });
        }

        View rowMoveToBin = v.findViewById(R.id.rowMoveToBin);
        View rowRestore = v.findViewById(R.id.rowRestoreToImportant);

        if (Message.CLASSIFICATION_BIN.equalsIgnoreCase(currentClassification)) {
            if (rowMoveToBin != null) rowMoveToBin.setVisibility(View.GONE);
            if (rowRestore != null) {
                rowRestore.setVisibility(View.VISIBLE);
                rowRestore.setOnClickListener(view -> {
                    if (listener != null) listener.onRestoreToImportant();
                    dismiss();
                });
            }
        } else {
            if (rowRestore != null) rowRestore.setVisibility(View.GONE);
            if (rowMoveToBin != null) {
                rowMoveToBin.setVisibility(View.VISIBLE);
                rowMoveToBin.setOnClickListener(view -> {
                    if (listener != null) listener.onMoveToBin();
                    dismiss();
                });
            }
        }

        return v;
    }

    @Override
    public int getTheme() {
        return R.style.BottomSheetDialogTheme;
    }
}
