package com.example.filestoragedemo;

import android.net.Uri;
import java.io.File;

public class FileModel {

    private final String name;
    private final long size;
    private final long dateMillis;
    private final Uri uri;
    private final boolean isExternal;

    // Constructor
    public FileModel(String name, long size, long dateMillis,
                     Uri uri, boolean isExternal) {
        this.name        = name;
        this.size        = size;
        this.dateMillis  = dateMillis;
        this.uri         = uri;
        this.isExternal  = isExternal;
    }

    // Build from internal File object
    public static FileModel fromInternalFile(File file) {
        if (file == null) return null;
        return new FileModel(
                file.getName(),
                file.length(),
                file.lastModified(),
                Uri.fromFile(file),
                false
        );
    }

    // Build from ExternalFile object
    public static FileModel fromExternalFile(ExternalFile ef) {
        if (ef == null) return null;
        return new FileModel(
                ef.getName(),
                ef.getSize(),
                ef.getDateModified(),
                ef.getUri(),
                true
        );
    }

    public String getName()      { return name != null ? name : "Unknown"; }
    public long getSize()        { return size; }
    public long getDateMillis()  { return dateMillis; }
    public Uri getUri()          { return uri; }
    public boolean isExternal()  { return isExternal; }

    // Human readable size
    public String getFormattedSize() {
        if (size <= 0) return "0 B";
        final String[] units = new String[] { "B", "KB", "MB", "GB", "TB" };
        int digitGroups = (int) (Math.log10(size)/Math.log10(1024));
        return new java.text.DecimalFormat("#,##0.#").format(size/Math.pow(1024, digitGroups)) + " " + units[digitGroups];
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FileModel fileModel = (FileModel) o;
        return name.equals(fileModel.name) && uri.equals(fileModel.uri);
    }

    @Override
    public int hashCode() {
        int result = name.hashCode();
        result = 31 * result + uri.hashCode();
        return result;
    }
}
