package com.example.filestoragedemo;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class StoragePagerAdapter extends FragmentStateAdapter {

    public StoragePagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        if (position == 0) {
            return new InternalStorageFragment();
        } else {
            return new ExternalStorageFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 2;
    }
}