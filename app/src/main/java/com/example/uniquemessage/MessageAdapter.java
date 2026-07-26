package com.example.uniquemessage;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import com.bumptech.glide.Glide;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

public class MessageAdapter extends ListAdapter<Message, RecyclerView.ViewHolder> {

    public interface OnMessageLongClick {
        void onLongClick(Message message, int position);
    }

    private final OnMessageLongClick longClickListener;

    public MessageAdapter(OnMessageLongClick longClickListener) {
        super(new DiffUtil.ItemCallback<Message>() {
            @Override
            public boolean areItemsTheSame(@NonNull Message oldItem, @NonNull Message newItem) {
                if (oldItem.id > 0 && newItem.id > 0) {
                    return oldItem.id == newItem.id;
                }
                if (oldItem.smsId > 0 && newItem.smsId > 0) {
                    return oldItem.smsId == newItem.smsId;
                }
                return oldItem.date == newItem.date && oldItem.type == newItem.type;
            }

            @Override
            public boolean areContentsTheSame(@NonNull Message oldItem, @NonNull Message newItem) {
                boolean textEquals = (oldItem.text == null && newItem.text == null) || (oldItem.text != null && oldItem.text.equals(newItem.text));
                boolean statusEquals = oldItem.translationStatus == newItem.translationStatus;
                boolean translatedEquals = (oldItem.translatedText == null && newItem.translatedText == null) || (oldItem.translatedText != null && oldItem.translatedText.equals(newItem.translatedText));
                boolean langEquals = (oldItem.translatedLanguage == null && newItem.translatedLanguage == null) || (oldItem.translatedLanguage != null && oldItem.translatedLanguage.equals(newItem.translatedLanguage));
                return textEquals && statusEquals && translatedEquals && langEquals;
            }
        });
        this.longClickListener = longClickListener;
    }

    @Override
    public int getItemViewType(int position) {
        return getItem(position).type;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == Message.TYPE_OUTGOING) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message_outgoing, parent, false);
            return new OutgoingVH(v);
        } else {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message_incoming, parent, false);
            return new IncomingVH(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message m = getItem(position);

        if (holder instanceof IncomingVH) {
            IncomingVH h = (IncomingVH) holder;
            h.avatar.setText(m.senderInitials != null ? m.senderInitials : "");
            ConversationAdapter.tintAvatar(h.avatar, h.itemView.getContext(), m.avatarColor);
            h.bubble.setText(m.text != null ? m.text : "");
            h.time.setText(m.time != null ? m.time : "");

            if (h.otpBadge != null) {
                h.otpBadge.setVisibility(m.isOtp ? View.VISIBLE : View.GONE);
            }

            bindTranslationCard(h.translatedCard, h.translatedLang, h.pbTranslating, h.translatedText, m);

            if (m.attachmentUri != null && !m.attachmentUri.isEmpty()) {
                h.attachment.setVisibility(View.VISIBLE);
                Glide.with(h.itemView.getContext())
                        .load(Uri.parse(m.attachmentUri))
                        .into(h.attachment);
                if (m.text == null || m.text.isEmpty()) {
                    h.bubble.setVisibility(View.GONE);
                } else {
                    h.bubble.setVisibility(View.VISIBLE);
                }
            } else {
                h.attachment.setVisibility(View.GONE);
                h.bubble.setVisibility(View.VISIBLE);
            }

            View.OnClickListener clickListener = v -> {
                int pos = holder.getBindingAdapterPosition();
                if (longClickListener != null && pos != RecyclerView.NO_POSITION) {
                    longClickListener.onLongClick(m, pos);
                }
            };
            h.bubble.setOnClickListener(clickListener);
            h.itemView.setOnClickListener(clickListener);
            h.bubble.setOnLongClickListener(v -> {
                clickListener.onClick(v);
                return true;
            });
            h.itemView.setOnLongClickListener(v -> {
                clickListener.onClick(v);
                return true;
            });
        } else if (holder instanceof OutgoingVH) {
            OutgoingVH h = (OutgoingVH) holder;
            h.bubble.setText(m.text != null ? m.text : "");
            h.time.setText(m.time != null ? m.time : "");

            bindTranslationCard(h.translatedCard, h.translatedLang, h.pbTranslating, h.translatedText, m);

            if (m.attachmentUri != null && !m.attachmentUri.isEmpty()) {
                h.attachment.setVisibility(View.VISIBLE);
                Glide.with(h.itemView.getContext())
                        .load(Uri.parse(m.attachmentUri))
                        .into(h.attachment);
                if (m.text == null || m.text.isEmpty()) {
                    h.bubble.setVisibility(View.GONE);
                } else {
                    h.bubble.setVisibility(View.VISIBLE);
                }
            } else {
                h.attachment.setVisibility(View.GONE);
                h.bubble.setVisibility(View.VISIBLE);
            }

            View.OnClickListener clickListener = v -> {
                int pos = holder.getBindingAdapterPosition();
                if (longClickListener != null && pos != RecyclerView.NO_POSITION) {
                    longClickListener.onLongClick(m, pos);
                }
            };
            h.bubble.setOnClickListener(clickListener);
            h.itemView.setOnClickListener(clickListener);
            h.bubble.setOnLongClickListener(v -> {
                clickListener.onClick(v);
                return true;
            });
            h.itemView.setOnLongClickListener(v -> {
                clickListener.onClick(v);
                return true;
            });
        }
    }

    private void bindTranslationCard(View card, TextView langTv, View progressBar, TextView textTv, Message m) {
        if (card == null) return;

        if (m.translationStatus == Message.STATUS_LOADING) {
            card.setVisibility(View.VISIBLE);
            if (langTv != null) langTv.setText("தமிழில்");
            if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
            if (textTv != null) textTv.setText("தமிழில் மொழிபெயர்க்கப்படுகிறது...");
        } else if (m.translationStatus == Message.STATUS_SUCCESS) {
            card.setVisibility(View.VISIBLE);
            if (langTv != null) langTv.setText(m.translatedLanguage != null ? m.translatedLanguage : "தமிழில்");
            if (progressBar != null) progressBar.setVisibility(View.GONE);
            if (textTv != null) textTv.setText(m.translatedText != null ? m.translatedText : "");
        } else if (m.translationStatus == Message.STATUS_ERROR) {
            card.setVisibility(View.VISIBLE);
            if (langTv != null) langTv.setText("தமிழில்");
            if (progressBar != null) progressBar.setVisibility(View.GONE);
            if (textTv != null) textTv.setText(m.translatedText != null && !m.translatedText.isEmpty() ? m.translatedText : "மொழிபெயர்ப்பு தற்போது கிடைக்கவில்லை.");
        } else if (m.translatedText != null && !m.translatedText.isEmpty()) {
            card.setVisibility(View.VISIBLE);
            if (langTv != null) langTv.setText(m.translatedLanguage != null ? m.translatedLanguage : "தமிழில்");
            if (progressBar != null) progressBar.setVisibility(View.GONE);
            if (textTv != null) textTv.setText(m.translatedText);
        } else {
            card.setVisibility(View.GONE);
        }
    }

    static class IncomingVH extends RecyclerView.ViewHolder {
        TextView avatar, bubble, time, translatedLang, translatedText, otpBadge;
        ImageView attachment;
        View translatedCard;
        View pbTranslating;

        IncomingVH(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.tvAvatar);
            bubble = itemView.findViewById(R.id.tvBubble);
            time = itemView.findViewById(R.id.tvTime);
            otpBadge = itemView.findViewById(R.id.tvOtpBadge);
            attachment = itemView.findViewById(R.id.ivAttachment);
            translatedCard = itemView.findViewById(R.id.translatedCard);
            if (translatedCard != null) {
                translatedLang = translatedCard.findViewById(R.id.tvTranslatedLang);
                translatedText = translatedCard.findViewById(R.id.tvTranslatedText);
                pbTranslating = translatedCard.findViewById(R.id.pbTranslating);
            }
        }
    }

    static class OutgoingVH extends RecyclerView.ViewHolder {
        TextView bubble, time, translatedLang, translatedText;
        ImageView attachment;
        View translatedCard;
        View pbTranslating;

        OutgoingVH(@NonNull View itemView) {
            super(itemView);
            bubble = itemView.findViewById(R.id.tvBubble);
            time = itemView.findViewById(R.id.tvTime);
            attachment = itemView.findViewById(R.id.ivAttachment);
            translatedCard = itemView.findViewById(R.id.translatedCard);
            if (translatedCard != null) {
                translatedLang = translatedCard.findViewById(R.id.tvTranslatedLang);
                translatedText = translatedCard.findViewById(R.id.tvTranslatedText);
                pbTranslating = translatedCard.findViewById(R.id.pbTranslating);
            }
        }
    }
}
