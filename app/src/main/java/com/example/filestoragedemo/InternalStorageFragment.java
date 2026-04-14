package com.example.filestoragedemo;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class InternalStorageFragment extends Fragment {

    private RecyclerView recyclerView;
    private FileAdapter adapter;
    private TextView tvNoFiles;
    private TextView tvFileCount;
    private EditText etSearch;
    private final List<FileModel> fileList = new ArrayList<>();
    private InternalFileManager fileManager;
    private FileCopyManager copyManager;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_internal, container, false);

        recyclerView = view.findViewById(R.id.recyclerViewInternal);
        tvNoFiles    = view.findViewById(R.id.tvNoFiles);
        tvFileCount  = view.findViewById(R.id.tvFileCount);
        etSearch     = view.findViewById(R.id.etSearch);

        fileManager = new InternalFileManager(requireContext());
        copyManager = new FileCopyManager(requireContext());

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new FileAdapter(fileList, new FileAdapter.OnFileDeleteListener() {
            @Override
            public void onFileClick(FileModel file) {
                showFileOptionsDialog(file);
            }

            @Override
            public void onDelete(FileModel file) {
                showDeleteConfirmDialog(file);
            }
        });
        recyclerView.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
                updateEmptyState();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        loadFiles();

        return view;
    }

    public void loadFiles() {
        executor.execute(() -> {
            List<File> freshFiles = fileManager.listFiles();
            List<FileModel> models = new ArrayList<>();
            for (File f : freshFiles) {
                models.add(FileModel.fromInternalFile(f));
            }
            mainHandler.post(() -> {
                if (!isAdded()) return;
                fileList.clear();
                fileList.addAll(models);
                adapter.updateList(fileList);
                updateFileCount();
                updateEmptyState();
            });
        });
    }

    public void showSaveDialog() {
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_save_file, null);

        EditText etFilename = dialogView.findViewById(R.id.etDialogFilename);
        EditText etContent  = dialogView.findViewById(R.id.etDialogContent);

        new AlertDialog.Builder(requireContext())
                .setTitle("Save Internal File")
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {
                    String rawName = etFilename.getText().toString().trim();
                    String content = etContent.getText().toString().trim();

                    if (rawName.isEmpty() || content.isEmpty()) {
                        Toast.makeText(requireContext(), "Fill all fields!", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String sanitized = rawName.replaceAll("[^a-zA-Z0-9._-]", "_");
                    final String filename = sanitized.contains(".") ? sanitized : sanitized + ".txt";

                    executor.execute(() -> {
                        boolean saved = fileManager.writeFile(filename, content);
                        mainHandler.post(() -> {
                            if (!isAdded()) return;
                            if (saved) {
                                Toast.makeText(requireContext(), "✓ File saved!", Toast.LENGTH_SHORT).show();
                                etSearch.setText("");
                                loadFiles();
                            } else {
                                Toast.makeText(requireContext(), "Save failed!", Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showFileOptionsDialog(FileModel file) {
        String[] options = {"📖 Read", "📤 Copy to External", "🔗 Share"};

        new AlertDialog.Builder(requireContext())
                .setTitle(file.getName())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: showReadDialog(file); break;
                        case 1: copyToExternal(file); break;
                        case 2: shareFile(file); break;
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void copyToExternal(FileModel file) {
        executor.execute(() -> {
            boolean copied = copyManager.copyInternalToExternal(file.getName());
            mainHandler.post(() -> {
                if (!isAdded()) return;
                if (copied) {
                    Toast.makeText(requireContext(), "✓ Copied to Downloads!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(), "Copy failed!", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void shareFile(FileModel file) {
        Intent shareIntent = copyManager.getShareIntent(file.getName());
        if (shareIntent != null) {
            startActivity(shareIntent);
        } else {
            Toast.makeText(requireContext(), "Could not share file!", Toast.LENGTH_SHORT).show();
        }
    }

    private void showReadDialog(FileModel file) {
        executor.execute(() -> {
            String result = fileManager.readFile(file.getName());
            final String content = (result == null || result.isEmpty()) ? "(Empty)" : result;
            mainHandler.post(() -> {
                if (!isAdded()) return;
                new AlertDialog.Builder(requireContext())
                        .setTitle("📄 " + file.getName())
                        .setMessage(content)
                        .setPositiveButton("OK", null)
                        .show();
            });
        });
    }

    private void showDeleteConfirmDialog(FileModel file) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete File")
                .setMessage("Delete " + file.getName() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    executor.execute(() -> {
                        boolean deleted = fileManager.deleteFile(file.getName());
                        mainHandler.post(() -> {
                            if (!isAdded()) return;
                            if (deleted) {
                                Toast.makeText(requireContext(), "Deleted!", Toast.LENGTH_SHORT).show();
                                loadFiles();
                            } else {
                                Toast.makeText(requireContext(), "Delete failed!", Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateFileCount() {
        int count = fileList.size();
        tvFileCount.setText(count + (count == 1 ? " file saved" : " files saved"));
    }

    private void updateEmptyState() {
        if (adapter.getItemCount() == 0) {
            tvNoFiles.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvNoFiles.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}