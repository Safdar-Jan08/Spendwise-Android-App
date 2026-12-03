package com.example.spendwise;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CategoriesFragment extends Fragment {

    private ExpenseDb db;
    private final List<Map.Entry<String, Double>> tiles = new ArrayList<>();
    private TileAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_categories, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = new ExpenseDb(requireContext());

        GridView grid = view.findViewById(R.id.gridCategories);
        adapter = new TileAdapter();
        grid.setAdapter(adapter);

        grid.setOnItemClickListener((parent, v, position, id) -> {
            Map.Entry<String, Double> entry = tiles.get(position);
            Toast.makeText(requireContext(),
                    getString(R.string.tile_toast_format, entry.getKey(), ExpenseDb.money(entry.getValue())),
                    Toast.LENGTH_SHORT).show();
        });

        view.findViewById(R.id.btnManageCategories).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CategoriesActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        tiles.clear();
        Map<String, Double> totals = db.getMonthTotalsByCategory(ExpenseDb.currentMonth());
        List<String> allCatNames = new ArrayList<>(db.getCategories());
        for (String cat : totals.keySet()) {
            if (!allCatNames.contains(cat)) {
                allCatNames.add(cat);
            }
        }
        for (String name : allCatNames) {
            Double t = totals.get(name);
            double total = (t == null) ? 0.0 : t;
            tiles.add(new AbstractMap.SimpleEntry<String, Double>(name, total));
        }
        adapter.notifyDataSetChanged();
    }

    /** Custom adapter for the GridView. */
    private class TileAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return tiles.size();
        }

        @Override
        public Object getItem(int position) {
            return tiles.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.item_category_tile, parent, false);
            }
            Map.Entry<String, Double> entry = tiles.get(position);
            String name = entry.getKey();

            ((TextView) convertView.findViewById(R.id.tvTileInitial))
                    .setText(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase());
            ((TextView) convertView.findViewById(R.id.tvTileName)).setText(name);
            ((TextView) convertView.findViewById(R.id.tvTileAmount))
                    .setText(getString(R.string.tile_amount_format, ExpenseDb.money(entry.getValue())));
            return convertView;
        }
    }
}