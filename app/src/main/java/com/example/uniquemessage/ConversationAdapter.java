package com.example.uniquemessage;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

public class ConversationAdapter extends ListAdapter<Conversation, ConversationAdapter.VH> {

    public interface OnConversationClick {
        void onClick(Conversation conversation);
    }

    public interface OnConversationLongClick {
        void onLongClick(Conversation conversation);
    }

    private final OnConversationClick listener;
    private final OnConversationLongClick longClickListener;

    public ConversationAdapter(OnConversationClick listener) {
        this(listener, null);
    }

    public ConversationAdapter(OnConversationClick listener, OnConversationLongClick longClickListener) {
        super(new DiffUtil.ItemCallback<Conversation>() {
            @Override
            public boolean areItemsTheSame(@NonNull Conversation oldItem, @NonNull Conversation newItem) {
                return oldItem.address != null && oldItem.address.equals(newItem.address);
            }

            @Override
            public boolean areContentsTheSame(@NonNull Conversation oldItem, @NonNull Conversation newItem) {
                return oldItem.lastMessage != null && oldItem.lastMessage.equals(newItem.lastMessage) &&
                       oldItem.date == newItem.date;
            }
        });
        this.listener = listener;
        this.longClickListener = longClickListener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Conversation c = getItem(position);
        Context ctx = holder.itemView.getContext();

        holder.avatar.setText(c.initials != null ? c.initials : "");
        tintAvatar(holder.avatar, ctx, c.avatarColor);

        holder.name.setText(c.name != null && !c.name.isEmpty() ? c.name : c.address);
        holder.lastMessage.setText(c.lastMessage != null ? c.lastMessage : "");
        holder.time.setText(c.time != null ? c.time : "");

        if (c.unreadCount > 0) {
            holder.badge.setVisibility(View.VISIBLE);
            holder.badge.setText(String.valueOf(c.unreadCount));
        } else {
            holder.badge.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onClick(c);
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onLongClick(c);
                return true;
            }
            return false;
        });
    }

    public static void tintAvatar(TextView avatarView, Context ctx, int colorRes) {
        if (avatarView == null || ctx == null || colorRes == 0) return;
        Drawable drawable = ContextCompat.getDrawable(ctx, R.drawable.bg_avatar_oval);
        if (drawable != null) {
            Drawable bg = drawable.mutate();
            if (bg instanceof GradientDrawable) {
                // Try to get the color, fallback to parseColor if not a resource ID
                try {
                    ((GradientDrawable) bg).setColor(ContextCompat.getColor(ctx, colorRes));
                } catch (Exception e) {
                    ((GradientDrawable) bg).setColor(colorRes);
                }
                avatarView.setBackground(bg);
            }
        }
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView avatar, name, lastMessage, time, badge;

        VH(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.tvAvatarInitials);
            name = itemView.findViewById(R.id.tvName);
            lastMessage = itemView.findViewById(R.id.tvLastMessage);
            time = itemView.findViewById(R.id.tvTime);
            badge = itemView.findViewById(R.id.tvUnreadBadge);
        }
    }
}
