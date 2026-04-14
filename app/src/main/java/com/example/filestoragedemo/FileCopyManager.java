package com.example.filestoragedemo;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.core.content.FileProvider;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;

public class FileCopyManager {

    private final Context context;
    private final InternalFileManager internalFM;
    private final ExternalFileManager externalFM;
    private static final String TAG = "FileCopyManager";

    public FileCopyManager(Context context) {
        this.context    = context;
        this.internalFM = new InternalFileManager(context);
        this.externalFM = new ExternalFileManager(context);
    }

    // Copy INTERNAL → EXTERNAL (Downloads)
    public boolean copyInternalToExternal(String filename) {
        try {
            // Read from internal
            String content = internalFM.readFile(filename);
            if (content == null) {
                Log.e(TAG, "Could not read internal file: " + filename);
                return false;
            }

            // Write to external with "copy_" prefix
            String newName = "copy_" + filename;
            boolean written = externalFM.writeFile(newName, content);
            Log.d(TAG, "Copy internal→external: " + written);
            return written;

        } catch (Exception e) {
            Log.e(TAG, "copyInternalToExternal failed: " + e.getMessage());
            return false;
        }
    }

    // Copy EXTERNAL → INTERNAL
    public boolean copyExternalToInternal(Uri uri, String filename) {
        try {
            // Read from external URI
            InputStream is = context.getContentResolver()
                    .openInputStream(uri);
            if (is == null) return false;

            StringBuilder sb = new StringBuilder();
            BufferedReader br = new BufferedReader(
                    new InputStreamReader(is));
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
            br.close();
            is.close();

            // Write to internal with "copy_" prefix
            String newName = "copy_" + filename;
            boolean written = internalFM.writeFile(newName,
                    sb.toString().trim());
            Log.d(TAG, "Copy external→internal: " + written);
            return written;

        } catch (IOException e) {
            Log.e(TAG, "copyExternalToInternal failed: " + e.getMessage());
            return false;
        }
    }

    // Share internal file via Intent
    public Intent getShareIntent(String filename) {
        File file = new File(context.getFilesDir(), filename);
        if (!file.exists()) {
            Log.e(TAG, "File not found for sharing: " + filename);
            return null;
        }

        Uri uri = FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".fileprovider",
                file);

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.putExtra(Intent.EXTRA_SUBJECT, filename);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        return Intent.createChooser(intent, "Share " + filename + " via");
    }

    // Share external file via Intent
    public Intent getShareExternalIntent(Uri fileUri, String filename) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_STREAM, fileUri);
        intent.putExtra(Intent.EXTRA_SUBJECT, filename);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        return Intent.createChooser(intent, "Share " + filename + " via");
    }
}