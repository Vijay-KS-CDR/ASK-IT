package com.example.uniquemessage;

import android.content.Context;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.uniquemessage.data.BinSettingsManager;

import java.util.Date;

public class BinMessagesAdapter extends ListAdapter<Message, BinMessagesAdapter.VH> {

    public interface OnBinItemClickListener {
        void onItemClick(Message message);
        void onRestoreClick(Message message);
    }

    private final OnBinItemClickListener listener;
    private final BinSettingsManager settingsManager;

    public BinMessagesAdapter(Context context, OnBinItemClickListener listener) {
        super(new DiffUtil.ItemCallback<Message>() {
            @Override
            public boolean areItemsTheSame(@NonNull Message oldItem, @NonNull Message newItem) {
                if (oldItem.id > 0 && newItem.id > 0) {
                    return oldItem.id == newItem.id;
                }
                return oldItem.date == newItem.date;
            }

            @Override
            public boolean areContentsTheSame(@NonNull Message oldItem, @NonNull Message newItem) {
                boolean textEquals = (oldItem.text == null && newItem.text == null) || (oldItem.text != null && oldItem.text.equals(newItem.text));
                boolean classificationEquals = (oldItem.classification == null && newItem.classification == null) || (oldItem.classification != null && oldItem.classification.equals(newItem.classification));
                return textEquals && classificationEquals && oldItem.isOtp == newItem.isOtp;
            }
        });
        this.listener = listener;
        this.settingsManager = new BinSettingsManager(context);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_bin_message, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Message m = getItem(position);
        Context ctx = holder.itemView.getContext();

        holder.avatar.setText(m.senderInitials != null ? m.senderInitials : "#");
        ConversationAdapter.tintAvatar(holder.avatar, ctx, m.avatarColor != 0 ? m.avatarColor : android.graphics.Color.parseColor("#9C27B0"));

        holder.sender.setText(m.address != null ? m.address : "");
        holder.messageSnippet.setText(m.text != null ? m.text : "");

        if (m.date > 0) {
            holder.date.setText(DateFormat.getDateFormat(ctx).format(new Date(m.date)));
        } else {
            holder.date.setText(m.time != null ? m.time : "");
        }

        if (m.isOtp) {
            holder.otpBadge.setVisibility(View.VISIBLE);
        } else {
            holder.otpBadge.setVisibility(View.GONE);
        }

        // Calculate retention remaining days
        int autoDeleteDays = settingsManager.getAutoDeleteDays();
        if (autoDeleteDays <= 0) {
            holder.expiryInfo.setText("Auto-delete off");
        } else {
            long movedTime = m.movedToBinTime > 0 ? m.movedToBinTime : m.date;
            long elapsedDays = (System.currentTimeMillis() - movedTime) / (1000 * 60 * 60 * 24);
            long remainingDays = autoDeleteDays - elapsedDays;
            if (remainingDays <= 0) {
                holder.expiryInfo.setText("Will be deleted today");
            } else if (remainingDays == 1) {
                holder.expiryInfo.setText("Will be deleted in 1 day");
            } else {
                holder.expiryInfo.setText("Will be deleted in " + remainingDays + " days");
            }
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(m);
        });

        holder.btnRestore.setOnClickListener(v -> {
            if (listener != null) listener.onRestoreClick(m);
        });
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView avatar, sender, otpBadge, date, messageSnippet, expiryInfo, btnRestore;

        VH(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.tvAvatarInitials);
            sender = itemView.findViewById(R.id.tvSender);
            otpBadge = itemView.findViewById(R.id.tvOtpBadge);
            date = itemView.findViewById(R.id.tvDate);
            messageSnippet = itemView.findViewById(R.id.tvMessageSnippet);
            expiryInfo = itemView.findViewById(R.id.tvExpiryInfo);
            btnRestore = itemView.findViewById(R.id.btnRestore);
        }
    }
}
