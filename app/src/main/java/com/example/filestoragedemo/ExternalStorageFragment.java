package com.example.filestoragedemo;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ExternalStorageFragment extends Fragment {

    private LinearLayout layoutPermission;
    private TextView tvPermissionStatus;
    private Button btnRequestPermission;
    private TextView tvExternalFileCount;
    private TextView tvNoFilesExternal;
    private RecyclerView recyclerViewExternal;
    private EditText etSearch;

    private FileAdapter adapter;
    private final List<FileModel> fileList = new ArrayList<>();
    private PermissionHelper permissionHelper;
    private ExternalFileManager fileManager;
    private FileCopyManager copyManager;

    // Background thread
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_external, container, false);

        // Connect views
        layoutPermission     = view.findViewById(R.id.layoutPermission);
        tvPermissionStatus   = view.findViewById(R.id.tvPermissionStatus);
        btnRequestPermission = view.findViewById(R.id.btnRequestPermission);
        tvExternalFileCount  = view.findViewById(R.id.tvExternalFileCount);
        tvNoFilesExternal    = view.findViewById(R.id.tvNoFilesExternal);
        recyclerViewExternal = view.findViewById(R.id.recyclerViewExternal);
        etSearch             = view.findViewById(R.id.etSearchExternal);

        // Set up managers
        fileManager = new ExternalFileManager(requireContext());
        copyManager = new FileCopyManager(requireContext());

        // Set up RecyclerView
        recyclerViewExternal.setLayoutManager(new LinearLayoutManager(getContext()));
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
        recyclerViewExternal.setAdapter(adapter);

        // Permission helper
        permissionHelper = new PermissionHelper(
                this,
                () -> {
                    showPermissionGranted();
                    loadFiles();
                    Toast.makeText(requireContext(),
                            R.string.permission_granted,
                            Toast.LENGTH_SHORT).show();
                },
                () -> {
                    showPermissionDenied();
                    Toast.makeText(requireContext(),
                            R.string.permission_denied,
                            Toast.LENGTH_SHORT).show();
                }
        );

        // Permission button
        btnRequestPermission.setOnClickListener(v -> {
            if (PermissionHelper.hasStoragePermission(requireContext())) {
                showPermissionGranted();
                loadFiles();
            } else {
                permissionHelper.requestPermissions();
            }
        });

        // Search bar
        if (etSearch != null) {
            etSearch.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s,
                                                        int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s,
                                                    int start, int before, int count) {
                    adapter.filter(s.toString());
                    updateEmptyState();
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        }

        checkPermissionOnStart();

        return view;
    }

    public void loadFiles() {
        if (!PermissionHelper.hasStoragePermission(requireContext())) return;

        executor.execute(() -> {
            List<FileModel> models = fileManager.listFiles();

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

    private void showFileOptionsDialog(FileModel file) {
        String[] options = {
                getString(R.string.option_read),
                getString(R.string.option_copy_internal),
                getString(R.string.option_share)
        };

        new AlertDialog.Builder(requireContext())
                .setTitle(file.getName())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            showReadDialog(file);
                            break;
                        case 1:
                            copyToInternal(file);
                            break;
                        case 2:
                            shareFile(file);
                            break;
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void copyToInternal(FileModel file) {
        executor.execute(() -> {
            boolean copied = copyManager.copyExternalToInternal(
                    file.getUri(), file.getName());
            mainHandler.post(() -> {
                if (!isAdded()) return;
                if (copied) {
                    Toast.makeText(requireContext(),
                            R.string.copied_to_internal,
                            Toast.LENGTH_SHORT).show();
                    refreshInternalFragment();
                } else {
                    Toast.makeText(requireContext(),
                            R.string.copy_failed,
                            Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void refreshInternalFragment() {
        if (getActivity() == null) return;
        for (Fragment f : getActivity()
                .getSupportFragmentManager().getFragments()) {
            if (f instanceof InternalStorageFragment && f.isAdded()) {
                ((InternalStorageFragment) f).loadFiles();
                return;
            }
        }
    }

    private void shareFile(FileModel file) {
        Intent shareIntent = copyManager.getShareExternalIntent(
                file.getUri(), file.getName());
        if (shareIntent != null) {
            startActivity(shareIntent);
        } else {
            Toast.makeText(requireContext(),
                    R.string.share_failed,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void showReadDialog(FileModel file) {
        executor.execute(() -> {
            String result = fileManager.readFile(file.getUri());
            final String content = (result == null || result.isEmpty())
                    ? getString(R.string.file_empty) : result;
            mainHandler.post(() -> {
                if (!isAdded()) return;
                new AlertDialog.Builder(requireContext())
                        .setTitle("📄  " + file.getName())
                        .setMessage(content)
                        .setPositiveButton(android.R.string.ok, null)
                        .show();
            });
        });
    }

    private void showDeleteConfirmDialog(FileModel file) {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.delete_file_title)
                .setMessage(getString(R.string.delete_confirm_format, file.getName()))
                .setPositiveButton(R.string.delete, (dialog, which) -> executor.execute(() -> {
                    boolean deleted = fileManager.deleteFile(file.getUri());
                    mainHandler.post(() -> {
                        if (!isAdded()) return;
                        if (deleted) {
                            Toast.makeText(requireContext(),
                                    R.string.file_deleted,
                                    Toast.LENGTH_SHORT).show();
                            loadFiles();
                        } else {
                            Toast.makeText(requireContext(),
                                    R.string.delete_failed,
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                }))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    public void showSaveDialog() {
        if (!PermissionHelper.hasStoragePermission(requireContext())) {
            Toast.makeText(requireContext(),
                    R.string.grant_permission_first,
                    Toast.LENGTH_SHORT).show();
            return;
        }

        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_save_file, null);
        EditText etFilename = dialogView.findViewById(R.id.etDialogFilename);
        EditText etContent  = dialogView.findViewById(R.id.etDialogContent);

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.save_to_downloads)
                .setView(dialogView)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String rawName = etFilename.getText().toString().trim();
                    String content = etContent.getText().toString().trim();

                    if (rawName.isEmpty()) {
                        Toast.makeText(requireContext(),
                                R.string.enter_filename,
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (content.isEmpty()) {
                        Toast.makeText(requireContext(),
                                R.string.enter_content,
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String sanitized = rawName.replaceAll(
                            "[^a-zA-Z0-9._-]", "_");
                    final String filename = sanitized.contains(".")
                            ? sanitized : sanitized + ".txt";

                    executor.execute(() -> {
                        boolean saved = fileManager.writeFile(filename, content);
                        mainHandler.post(() -> {
                            if (!isAdded()) return;
                            if (saved) {
                                Toast.makeText(requireContext(),
                                        R.string.saved_to_downloads,
                                        Toast.LENGTH_SHORT).show();
                                loadFiles();
                            } else {
                                Toast.makeText(requireContext(),
                                        R.string.save_failed,
                                        Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void checkPermissionOnStart() {
        if (PermissionHelper.hasStoragePermission(requireContext())) {
            showPermissionGranted();
            loadFiles();
        } else {
            showPermissionNotGranted();
        }
    }

    private void showPermissionGranted() {
        layoutPermission.setVisibility(View.GONE);
        tvExternalFileCount.setVisibility(View.VISIBLE);
        recyclerViewExternal.setVisibility(View.VISIBLE);
        if (etSearch != null) etSearch.setVisibility(View.VISIBLE);
    }

    private void showPermissionNotGranted() {
        layoutPermission.setVisibility(View.VISIBLE);
        tvPermissionStatus.setText(R.string.permission_required_external);
        btnRequestPermission.setVisibility(View.VISIBLE);
        tvExternalFileCount.setVisibility(View.GONE);
        recyclerViewExternal.setVisibility(View.GONE);
        tvNoFilesExternal.setVisibility(View.GONE);
        if (etSearch != null) etSearch.setVisibility(View.GONE);
    }

    private void showPermissionDenied() {
        layoutPermission.setVisibility(View.VISIBLE);
        tvPermissionStatus.setText(R.string.permission_denied_settings);
        btnRequestPermission.setText(R.string.open_settings);
        btnRequestPermission.setOnClickListener(v -> {
            Intent intent = new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.fromParts("package",
                    requireContext().getPackageName(), null));
            startActivity(intent);
        });
    }

    private void updateFileCount() {
        int count = fileList.size();
        tvExternalFileCount.setText(getResources().getQuantityString(R.plurals.files_found, count, count));
    }

    private void updateEmptyState() {
        if (adapter.getItemCount() == 0) {
            tvNoFilesExternal.setVisibility(View.VISIBLE);
            recyclerViewExternal.setVisibility(View.GONE);
        } else {
            tvNoFilesExternal.setVisibility(View.GONE);
            recyclerViewExternal.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}