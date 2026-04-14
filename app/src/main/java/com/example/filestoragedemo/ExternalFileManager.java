package com.example.filestoragedemo;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public class ExternalFileManager {

    private final ContentResolver resolver;
    private static final String TAG = "ExternalFileManager";

    public ExternalFileManager(Context context) {
        this.resolver = context.getContentResolver();
    }

    /**
     * WRITE file to external storage (Downloads folder)
     */
    public boolean writeFile(String filename, String content) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+ — use MediaStore (Scoped Storage)
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, filename);
            values.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
            values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

            Uri collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
            Uri fileUri = resolver.insert(collection, values);

            if (fileUri == null) {
                Log.e(TAG, "Failed to create MediaStore entry");
                return false;
            }

            try (OutputStream os = resolver.openOutputStream(fileUri)) {
                if (os != null) {
                    os.write(content.getBytes());
                    os.flush();
                    Log.d(TAG, "File written to MediaStore: " + filename);
                    return true;
                }
            } catch (IOException e) {
                Log.e(TAG, "Write failed: " + e.getMessage());
                // Clean up empty entry
                resolver.delete(fileUri, null, null);
            }
            return false;

        } else {
            // Android 9 and below — Direct File Access
            File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (!dir.exists()) {
                if (!dir.mkdirs()) {
                    Log.e(TAG, "Failed to create directory: " + dir.getAbsolutePath());
                    return false;
                }
            }
            File file = new File(dir, filename);
            try (FileWriter fw = new FileWriter(file)) {
                fw.write(content);
                Log.d(TAG, "File written (legacy): " + filename);
                return true;
            } catch (IOException e) {
                Log.e(TAG, "Legacy write failed: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * READ file content from Uri
     */
    public String readFile(Uri uri) {
        StringBuilder sb = new StringBuilder();
        try (InputStream is = resolver.openInputStream(uri);
             BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            if (is == null) return null;
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
        } catch (IOException e) {
            Log.e(TAG, "Read failed: " + e.getMessage());
            return null;
        }
        return sb.toString().trim();
    }

    /**
     * DELETE file by Uri
     */
    public boolean deleteFile(Uri uri) {
        try {
            int rows = resolver.delete(uri, null, null);
            return rows > 0;
        } catch (Exception e) {
            Log.e(TAG, "Delete failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * LIST all text files in Downloads
     */
    public List<FileModel> listFiles() {
        List<FileModel> result = new ArrayList<>();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            String[] projection = {
                    MediaStore.Downloads._ID,
                    MediaStore.Downloads.DISPLAY_NAME,
                    MediaStore.Downloads.SIZE,
                    MediaStore.Downloads.DATE_ADDED
            };

            String selection = MediaStore.Downloads.MIME_TYPE + " = ?";
            String[] selectionArgs = {"text/plain"};

            try (Cursor cursor = resolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection, selection, selectionArgs,
                    MediaStore.Downloads.DATE_ADDED + " DESC")) {

                if (cursor != null) {
                    int idCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID);
                    int nameCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME);
                    int sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.SIZE);
                    int dateCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DATE_ADDED);

                    while (cursor.moveToNext()) {
                        long id = cursor.getLong(idCol);
                        Uri uri = Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, String.valueOf(id));
                        String name = cursor.getString(nameCol);
                        long size = cursor.getLong(sizeCol);
                        long date = cursor.getLong(dateCol) * 1000L;
                        result.add(new FileModel(name, size, date, uri, true));
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "MediaStore query failed: " + e.getMessage());
            }

        } else {
            // Legacy approach
            File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.getName().toLowerCase().endsWith(".txt")) {
                        result.add(FileModel.fromInternalFile(f));
                    }
                }
            }
        }
        return result;
    }
}