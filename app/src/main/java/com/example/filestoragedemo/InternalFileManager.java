package com.example.filestoragedemo;

import android.content.Context;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class InternalFileManager {

    private final Context context;
    private static final String TAG = "InternalFileManager";

    public InternalFileManager(Context context) {
        this.context = context;
    }

    // WRITE a file
    public boolean writeFile(String filename, String content) {
        try (FileOutputStream fos =
                     context.openFileOutput(filename, Context.MODE_PRIVATE)) {
            fos.write(content.getBytes());
            Log.d(TAG, "File written: " + filename);
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Write failed: " + e.getMessage());
            return false;
        }
    }

    // READ a file
    public String readFile(String filename) {
        StringBuilder sb = new StringBuilder();
        try (FileInputStream fis = context.openFileInput(filename);
             InputStreamReader isr = new InputStreamReader(fis);
             BufferedReader br = new BufferedReader(isr)) {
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

    // LIST all saved files
    public List<File> listFiles() {
        File dir = context.getFilesDir();
        File[] files = dir.listFiles();
        if (files != null) {
            return Arrays.asList(files);
        }
        return new ArrayList<>();
    }

    // DELETE a file
    public boolean deleteFile(String filename) {
        boolean deleted = context.deleteFile(filename);
        Log.d(TAG, "File deleted: " + filename + " → " + deleted);
        return deleted;
    }
}