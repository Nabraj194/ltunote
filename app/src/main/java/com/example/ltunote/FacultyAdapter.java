package com.example.ltunote;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class FacultyAdapter
        extends RecyclerView.Adapter<FacultyAdapter.FacultyViewHolder> {

    public interface OnFacultyClickListener {
        void onFacultyClick(Faculty faculty);
    }

    private final List<Faculty> faculties;
    private final OnFacultyClickListener listener;

    public FacultyAdapter(
            List<Faculty> faculties,
            OnFacultyClickListener listener) {

        this.faculties = faculties;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FacultyViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_faculty, parent, false);

        return new FacultyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull FacultyViewHolder holder,
            int position) {

        Faculty faculty = faculties.get(position);

        holder.tvName.setText(faculty.getName());

        holder.tvSubtitle.setText("Study Materials");

        holder.tvIcon.setText(
                getFacultyIcon(faculty.getName())
        );

        holder.itemView.setOnClickListener(v ->
                listener.onFacultyClick(faculty)
        );
    }

    private String getFacultyIcon(String name) {

        if (name == null) {
            return "🎓";
        }

        String facultyName = name.toLowerCase().trim();

        // Computer Engineering
        if (facultyName.contains("com eng")
                || facultyName.contains("computer engineering")
                || facultyName.contains("computer")) {

            return "💻";
        }

        // B.Tech in IT
        else if (facultyName.contains("b.tech in it")
                || facultyName.equals("it")
                || facultyName.contains("information technology")) {

            return "🖥️";
        }

        // B.Tech in CSAI
        else if (facultyName.contains("csai")
                || facultyName.contains("artificial intelligence")
                || facultyName.contains("ai")) {

            return "🤖";
        }

        // Civil Engineering
        else if (facultyName.contains("civil")) {

            return "🏗️";
        }

        // Extra Dose
        else if (facultyName.contains("extra dose")) {

            return "📚";
        }

        // Default
        else {

            return "🎓";
        }
    }
    @Override
    public int getItemCount() {
        return faculties.size();
    }

    static class FacultyViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvName;
        TextView tvSubtitle;
        TextView tvIcon;

        FacultyViewHolder(@NonNull View itemView) {
            super(itemView);

            tvName = itemView.findViewById(
                    R.id.tv_faculty_name
            );

            tvSubtitle = itemView.findViewById(
                    R.id.tv_faculty_subtitle
            );

            tvIcon = itemView.findViewById(
                    R.id.tv_faculty_icon
            );
        }
    }
}