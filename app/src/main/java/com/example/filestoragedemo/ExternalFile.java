package com.example.filestoragedemo;

import android.net.Uri;

public class ExternalFile {
    private final Uri uri;
    private final String name;
    private final long size;
    private final long dateModified;

    public ExternalFile(Uri uri, String name, long size, long dateModified) {
        this.uri = uri;
        this.name = name;
        this.size = size;
        this.dateModified = dateModified;
    }

    public Uri getUri() {
        return uri;
    }

    public String getName() {
        return name;
    }

    public long getSize() {
        return size;
    }

    public long getDateModified() {
        return dateModified;
    }
}