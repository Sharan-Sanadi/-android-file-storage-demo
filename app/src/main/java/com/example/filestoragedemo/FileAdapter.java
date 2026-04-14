package com.example.filestoragedemo;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class FileAdapter extends RecyclerView.Adapter<FileAdapter.FileViewHolder> {

    private final List<FileModel> fileList = new ArrayList<>();
    private final List<FileModel> fileListFull = new ArrayList<>();
    private final OnFileDeleteListener deleteListener;

    public interface OnFileDeleteListener {
        void onFileClick(FileModel file);
        void onDelete(FileModel file);
    }

    public FileAdapter(List<FileModel> initialList, OnFileDeleteListener listener) {
        if (initialList != null) {
            this.fileList.addAll(initialList);
            this.fileListFull.addAll(initialList);
        }
        this.deleteListener = listener;
    }

    @NonNull
    @Override
    public FileViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_file, parent, false);
        return new FileViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FileViewHolder holder, int position) {
        FileModel file = fileList.get(position);

        // File name
        holder.tvFileName.setText(file.getName());

        // Metadata
        String date = new SimpleDateFormat("dd MMM yyyy HH:mm",
                Locale.getDefault()).format(new Date(file.getDateMillis()));
        holder.tvFileMeta.setText(file.getFormattedSize() + "  •  " + date);

        // File type tag + emoji
        String ext = getExtension(file.getName());
        holder.tvFileType.setText(ext);
        holder.tvFileIcon.setText(getFileEmoji(ext));

        // Tap item = read
        holder.itemView.setOnClickListener(v -> {
            if (deleteListener != null) deleteListener.onFileClick(file);
        });

        // Tap delete
        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) deleteListener.onDelete(file);
        });
    }

    @Override
    public int getItemCount() {
        return fileList.size();
    }

    // Filter by name
    public void filter(String query) {
        fileList.clear();
        if (query == null || query.isEmpty()) {
            fileList.addAll(fileListFull);
        } else {
            String lower = query.toLowerCase(Locale.getDefault());
            for (FileModel f : fileListFull) {
                if (f.getName().toLowerCase(Locale.getDefault())
                        .contains(lower)) {
                    fileList.add(f);
                }
            }
        }
        notifyDataSetChanged();
    }

    // Update list
    public void updateList(List<FileModel> newList) {
        fileList.clear();
        fileListFull.clear();
        if (newList != null) {
            fileList.addAll(newList);
            fileListFull.addAll(newList);
        }
        notifyDataSetChanged();
    }

    private String getExtension(String filename) {
        int dot = filename.lastIndexOf(".");
        if (dot >= 0 && dot < filename.length() - 1) {
            return "." + filename.substring(dot + 1).toLowerCase();
        }
        return ".file";
    }

    private String getFileEmoji(String extension) {
        switch (extension) {
            case ".txt":  return "📄";
            case ".pdf":  return "📕";
            case ".jpg":
            case ".png":  return "🖼️";
            case ".mp3":  return "🎵";
            case ".json": return "📋";
            default:      return "📁";
        }
    }

    public static class FileViewHolder extends RecyclerView.ViewHolder {
        TextView tvFileName, tvFileMeta, tvFileType, tvFileIcon;
        ImageButton btnDelete;

        public FileViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFileName = itemView.findViewById(R.id.tvFileName);
            tvFileMeta = itemView.findViewById(R.id.tvFileMeta);
            tvFileType = itemView.findViewById(R.id.tvFileType);
            tvFileIcon = itemView.findViewById(R.id.tvFileIcon);
            btnDelete  = itemView.findViewById(R.id.btnDelete);
        }
    }
}