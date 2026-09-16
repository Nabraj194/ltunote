package com.example.ltunote;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ResourceAdapter extends RecyclerView.Adapter<ResourceAdapter.ViewHolder> {

    public interface OnDownloadClickListener {
        void onDownload(Resource resource);
    }

    public interface OnReportClickListener {
        void onReport(Resource resource);
    }

    private List<Resource> resources;
    private final OnDownloadClickListener downloadListener;
    private final OnReportClickListener reportListener;

    public ResourceAdapter(List<Resource> resources,
                           OnDownloadClickListener downloadListener,
                           OnReportClickListener reportListener) {
        this.resources = resources;
        this.downloadListener = downloadListener;
        this.reportListener = reportListener;
    }

    public void updateList(List<Resource> newList) {
        this.resources = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_resource, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Resource r = resources.get(position);
        holder.title.setText(r.getTitle());
        holder.subtitle.setText(r.getType() + " · " + r.getTerm());

        // TEMPORARY DEBUG: confirms whether taps are reaching this listener at all.
        // Remove this Toast once the report dialog is confirmed working.
        if (holder.reportButton == null) {
            android.util.Log.e("ResourceAdapter", "reportButton is NULL — check R.id.btn_report exists in item_resource.xml");
        }

        holder.downloadButton.setOnClickListener(v -> {
            if (downloadListener != null) downloadListener.onDownload(r);
        });

        if (holder.reportButton != null) {
            holder.reportButton.setOnClickListener(v -> {
                Toast.makeText(v.getContext(), "Report button tapped", Toast.LENGTH_SHORT).show();
                if (reportListener != null) {
                    reportListener.onReport(r);
                } else {
                    Log_reportListenerNull();
                }
            });
        }
    }

    private void Log_reportListenerNull() {
        android.util.Log.e("ResourceAdapter", "reportListener is NULL — check the adapter was constructed with a report callback");
    }

    @Override
    public int getItemCount() {
        return resources.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, subtitle;
        View downloadButton, reportButton;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tv_file_name);
            subtitle = itemView.findViewById(R.id.tv_file_meta);
            downloadButton = itemView.findViewById(R.id.btn_download);
            reportButton = itemView.findViewById(R.id.btn_report);
        }
    }
}