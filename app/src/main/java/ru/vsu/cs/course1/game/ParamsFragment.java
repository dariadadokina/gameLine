package ru.vsu.cs.course1.game;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

public class ParamsFragment extends Fragment {

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_params, container, false);

        Button easyButton = view.findViewById(R.id.button_easy);
        Button mediumButton = view.findViewById(R.id.button_medium);
        Button hardButton = view.findViewById(R.id.button_hard);

        easyButton.setOnClickListener(v -> startGame(7, 7, 5, 2, 4));

        mediumButton.setOnClickListener(v -> startGame(9, 9, 7, 3, 5));

        hardButton.setOnClickListener(v -> startGame(12, 12, 9, 4, 6));

        return view;
    }

    private void startGame(int rows, int cols, int colors, int newBalls, int lineLength) {
        Bundle bundle = new Bundle();
        bundle.putInt("rows", rows);
        bundle.putInt("cols", cols);
        bundle.putInt("colors", colors);
        bundle.putInt("newBalls", newBalls);
        bundle.putInt("lineLength", lineLength);

        NavHostFragment.findNavController(this)
                .navigate(R.id.action_ParamsFragment_to_GameFieldFragment, bundle);
    }
}