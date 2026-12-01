package com.example.ltunote;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExtraDoseAdapter extends RecyclerView.Adapter<ExtraDoseAdapter.ViewHolder> {

    public interface OnDeleteClickListener {
        void onDeleteClick(ExtraDose extraDose);
    }

    private final List<ExtraDose> extraDoseList;
    private final boolean isAdmin;
    private final OnDeleteClickListener deleteClickListener;

    public ExtraDoseAdapter(List<ExtraDose> extraDoseList, boolean isAdmin, OnDeleteClickListener deleteClickListener) {
        this.extraDoseList = extraDoseList;
        this.isAdmin = isAdmin;
        this.deleteClickListener = deleteClickListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_extra_dose, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ExtraDose item = extraDoseList.get(position);

        holder.tvTitle.setText(item.getTitle() != null ? item.getTitle() : "Extra Dose");
        holder.tvContent.setText(item.getContent() != null ? item.getContent() : "");

        String category = item.getCategory() != null ? item.getCategory() : "General";
        holder.tvCategory.setText(getCategoryIcon(category) + " " + category);

        if (item.getCreatedAt() != null) {
            Timestamp timestamp = item.getCreatedAt();
            Date date = timestamp.toDate();
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
            holder.tvDate.setText(sdf.format(date));
        } else {
            holder.tvDate.setText("");
        }

        if (item.isHasFile() && item.getFileUrl() != null && !item.getFileUrl().isEmpty()) {
            holder.tvAttachment.setVisibility(View.VISIBLE);
            String name = item.getFileName() != null && !item.getFileName().isEmpty()
                    ? item.getFileName() : "Attachment";
            holder.tvAttachment.setText("📎 " + name);

            holder.tvAttachment.setOnClickListener(v -> {
                Context context = v.getContext();
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(item.getFileUrl()));
                    context.startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(context, "Cannot open attachment", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            holder.tvAttachment.setVisibility(View.GONE);
        }

        if (isAdmin && deleteClickListener != null) {
            holder.btnDelete.setVisibility(View.VISIBLE);
            holder.btnDelete.setOnClickListener(v -> deleteClickListener.onDeleteClick(item));
        } else {
            holder.btnDelete.setVisibility(View.GONE);
        }
    }

    private String getCategoryIcon(String category) {
        switch (category.toLowerCase(Locale.ROOT)) {
            case "iq question":
            case "iq questions":
            case "iq":
                return "🧠";
            case "tip & trick":
            case "tips & tricks":
            case "tip":
            case "tips":
                return "💡";
            case "funny / fun":
            case "funny / meme":
            case "funny":
            case "fun":
                return "😂";
            case "knowledge bytes":
            case "knowledge byte":
            case "knowledge":
                return "📖";
            default:
                return "✨";
        }
    }

    @Override
    public int getItemCount() {
        return extraDoseList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCategory;
        TextView tvDate;
        TextView tvTitle;
        TextView tvContent;
        TextView tvAttachment;
        ImageButton btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategory = itemView.findViewById(R.id.tv_category);
            tvDate = itemView.findViewById(R.id.tv_date);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvContent = itemView.findViewById(R.id.tv_content);
            tvAttachment = itemView.findViewById(R.id.tv_attachment);
            btnDelete = itemView.findViewById(R.id.btn_delete_extra_dose);
        }
    }
}
