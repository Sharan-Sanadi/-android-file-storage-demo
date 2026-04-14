package com.example.filestoragedemo;

import android.content.Context;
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

public class ExternalFileAdapter extends RecyclerView.Adapter<ExternalFileAdapter.ViewHolder> {

    private final List<ExternalFile> fileList;
    private final List<ExternalFile> fileListFull;
    private final OnExternalFileListener listener;

    public interface OnExternalFileListener {
        void onFileClick(ExternalFile file);
        void onDelete(ExternalFile file);
    }

    public ExternalFileAdapter(List<ExternalFile> fileList,
                               OnExternalFileListener listener) {
        this.fileList     = new ArrayList<>(fileList);
        this.fileListFull = new ArrayList<>(fileList);
        this.listener     = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_file, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ExternalFile file = fileList.get(position);
        Context context = holder.itemView.getContext();

        // File name
        holder.tvFileName.setText(file.getName());

        // Metadata
        String date = new SimpleDateFormat("dd MMM yyyy HH:mm",
                Locale.getDefault()).format(new Date(file.getDateModified()));
        
        holder.tvFileMeta.setText(context.getString(R.string.file_meta_format, 
                (int)(file.getSize() / 1024), date));

        // Extension tag + emoji
        String ext = getExtension(file.getName());
        holder.tvFileType.setText(ext);
        holder.tvFileIcon.setText(getFileEmoji(ext));

        // Tap item = read
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onFileClick(file);
        });

        // Tap delete
        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDelete(file);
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
            for (ExternalFile f : fileListFull) {
                if (f.getName().toLowerCase(Locale.getDefault())
                        .contains(lower)) {
                    fileList.add(f);
                }
            }
        }
        notifyDataSetChanged();
    }

    // Update full list
    public void updateList(List<ExternalFile> newList) {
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

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvFileName, tvFileMeta, tvFileType, tvFileIcon;
        ImageButton btnDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFileName = itemView.findViewById(R.id.tvFileName);
            tvFileMeta = itemView.findViewById(R.id.tvFileMeta);
            tvFileType = itemView.findViewById(R.id.tvFileType);
            tvFileIcon = itemView.findViewById(R.id.tvFileIcon);
            btnDelete  = itemView.findViewById(R.id.btnDelete);
        }
    }
}