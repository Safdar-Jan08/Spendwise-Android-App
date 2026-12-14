package com.example.spendwise;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

public class HomeActivity extends AppCompatActivity {

    public static final String RESULT_SORT = "sort_changed";

    private DrawerLayout drawer;
    private NavigationView navView;
    private ExpenseDb db;
    private UserStore store;

    // Asks for the notification permission (Android 13+)
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        store = new UserStore(this);
        db = new ExpenseDb(this);

        // ----- Toolbar (hosts the OPTIONS MENU) -----
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        // ----- Navigation drawer -----
        drawer = findViewById(R.id.drawerLayout);
        navView = findViewById(R.id.navView);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(this, drawer, toolbar,
                R.string.drawer_open, R.string.drawer_close);
        drawer.addDrawerListener(toggle);
        toggle.syncState();

        navView.setNavigationItemSelectedListener(this::onNavItemSelected);
        fillDrawerHeader();

        // ----- Tabs -----
        TabLayout tabLayout = findViewById(R.id.tabLayout);
        ViewPager2 viewPager = findViewById(R.id.viewPager);
        viewPager.setAdapter(new HomePagerAdapter(this));

        String[] titles = {
                getString(R.string.tab_expenses),
                getString(R.string.tab_summary),
                getString(R.string.tab_categories)
        };
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> tab.setText(titles[position])).attach();

        // ----- Back button closes the drawer first -----
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawer.isDrawerOpen(GravityCompat.START)) {
                    drawer.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        requestNotificationPermission();
    }

    @Override
    protected void onResume() {
        super.onResume();
        navView.setCheckedItem(R.id.nav_home);   // highlight "Home" when coming back
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void fillDrawerHeader() {
        View header = navView.getHeaderView(0);
        String name = store.getName();
        ((TextView) header.findViewById(R.id.tvNavAvatar))
                .setText(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase());
        ((TextView) header.findViewById(R.id.tvNavName)).setText(name);
        ((TextView) header.findViewById(R.id.tvNavEmail)).setText(store.getEmail());
    }

    // ================= NAVIGATION DRAWER =================

    private boolean onNavItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.nav_dashboard) {
            open(DashboardActivity.class);
        } else if (id == R.id.nav_add) {
            open(AddExpenseActivity.class);
        } else if (id == R.id.nav_budget) {
            open(BudgetActivity.class);
        } else if (id == R.id.nav_reports) {
            open(ReportsActivity.class);
        } else if (id == R.id.nav_categories) {
            open(CategoriesActivity.class);
        } else if (id == R.id.nav_profile) {
            open(ProfileActivity.class);
        } else if (id == R.id.nav_sync) {
            open(SyncActivity.class);
        } else if (id == R.id.nav_rates) {
            open(CurrencyActivity.class);
        } else if (id == R.id.nav_browser) {
            open(BrowserActivity.class);
        } else if (id == R.id.nav_atm) {
            openNearbyAtms();
        } else if (id == R.id.nav_logout) {
            confirmLogout();
        }
        // nav_home: already here, just close the drawer

        drawer.closeDrawer(GravityCompat.START);
        return true;
    }

    private void open(Class<?> target) {
        startActivity(new Intent(HomeActivity.this, target));   // explicit Intent
    }

    /** Map integration: an implicit Intent opens Google Maps searching for ATMs. */
    private void openNearbyAtms() {
        Uri geo = Uri.parse("geo:0,0?q=" + Uri.encode("ATM near me"));
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, geo));
        } catch (ActivityNotFoundException e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.google.com/maps/search/ATM+near+me")));
            } catch (ActivityNotFoundException e2) {
                Toast.makeText(this, "No maps app or browser found", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // ================= OPTIONS MENU =================

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_home_options, menu);

        int mode = db.getSortMode();
        int checkedId;
        if (mode == ExpenseDb.SORT_OLDEST) {
            checkedId = R.id.sort_oldest;
        } else if (mode == ExpenseDb.SORT_HIGHEST) {
            checkedId = R.id.sort_highest;
        } else if (mode == ExpenseDb.SORT_LOWEST) {
            checkedId = R.id.sort_lowest;
        } else {
            checkedId = R.id.sort_newest;
        }
        MenuItem checked = menu.findItem(checkedId);
        if (checked != null) checked.setChecked(true);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_add) {
            open(AddExpenseActivity.class);
            return true;
        } else if (id == R.id.sort_newest) {
            applySort(item, ExpenseDb.SORT_NEWEST);
            return true;
        } else if (id == R.id.sort_oldest) {
            applySort(item, ExpenseDb.SORT_OLDEST);
            return true;
        } else if (id == R.id.sort_highest) {
            applySort(item, ExpenseDb.SORT_HIGHEST);
            return true;
        } else if (id == R.id.sort_lowest) {
            applySort(item, ExpenseDb.SORT_LOWEST);
            return true;
        } else if (id == R.id.action_dark_mode) {
            toggleDarkMode();
            return true;
        } else if (id == R.id.action_about) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.about_title)
                    .setMessage(R.string.about_message)
                    .setPositiveButton(R.string.btn_ok, null)
                    .show();
            return true;
        } else if (id == R.id.action_logout) {
            confirmLogout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void applySort(MenuItem item, int mode) {
        db.setSortMode(mode);
        item.setChecked(true);
        // Tell the Expenses tab to reload
        getSupportFragmentManager().setFragmentResult(RESULT_SORT, new Bundle());
    }

    private void toggleDarkMode() {
        boolean isNight = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        int mode = isNight ? AppCompatDelegate.MODE_NIGHT_NO : AppCompatDelegate.MODE_NIGHT_YES;
        store.setThemeMode(mode);
        AppCompatDelegate.setDefaultNightMode(mode);   // recreates the screen automatically
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout_title)
                .setMessage(R.string.logout_message)
                .setPositiveButton(R.string.btn_yes_logout, (dialog, which) -> {
                    Intent intent = new Intent(HomeActivity.this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }
}