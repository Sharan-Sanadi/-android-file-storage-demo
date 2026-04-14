package com.example.filestoragedemo;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

public class MainActivity extends AppCompatActivity {

    private ViewPager2 viewPager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TabLayout tabLayout = findViewById(R.id.tabLayout);
        viewPager = findViewById(R.id.viewPager);
        FloatingActionButton fab = findViewById(R.id.fab);

        StoragePagerAdapter adapter = new StoragePagerAdapter(this);
        viewPager.setAdapter(adapter);

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            if (position == 0) {
                tab.setText(R.string.tab_internal);
            } else {
                tab.setText(R.string.tab_external);
            }
        }).attach();

        fab.setOnClickListener(view -> {
            int currentTab = viewPager.getCurrentItem();

            for (Fragment f : getSupportFragmentManager().getFragments()) {

                if (!f.isAdded()) continue;

                // Internal tab
                if (currentTab == 0 && f instanceof InternalStorageFragment) {
                    ((InternalStorageFragment) f).showSaveDialog();
                    return;
                }

                // External tab
                if (currentTab == 1 && f instanceof ExternalStorageFragment) {
                    ((ExternalStorageFragment) f).showSaveDialog();
                    return;
                }
            }

            // Fallback
            Toast.makeText(this,
                    R.string.fragment_not_ready,
                    Toast.LENGTH_SHORT).show();
        });
    }
}