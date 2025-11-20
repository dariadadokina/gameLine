package ru.vsu.cs.course1.game;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Bundle;
import android.os.Handler;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.io.Serializable;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import ru.vsu.cs.course1.game.databinding.FragmentGameFieldBinding;
import ru.vsu.cs.utils.AndroidUtils;

public class GameFieldFragment extends Fragment {
    private FragmentGameFieldBinding binding;
    private TextView scoreTextView;
    private TextView timeTextView;

    private static final int[] COLORS = {
            Color.BLUE,
            Color.RED,
            Color.YELLOW,
            Color.GREEN,
            Color.MAGENTA,
            Color.CYAN,
            Color.rgb(255, 200, 0),
            Color.rgb(255, 175, 175),
            Color.GRAY
    };

    private static final float LINE_WIDTH = 1;

    private AndroidUtils utils;
    private GameParams params = new GameParams();
    private Game game = new Game();
    private GameFieldView gameFieldView;
    private CellCoord selectedCell;
    private Handler timeHandler;
    private Runnable timeRunnable;
    private long startTime;
    private long elapsedTime;

    private Handler animationHandler = new Handler();
    private List<CellCoord> currentPath;
    private float animationProgress = 0f;
    private boolean isAnimating = false;
    private int currentSegment = 0;

    public static class GameFieldView extends View {
        private final AndroidUtils utils;
        private GameFieldFragment parentView;
        private float lastTouchX = -1, lastTouchY = -1;

        @SuppressLint("ClickableViewAccessibility")
        public GameFieldView(Context context, @Nullable AttributeSet attrs) {
            super(context, attrs);
            setOnTouchListener((view, motionEvent) -> {
                lastTouchX = motionEvent.getX();
                lastTouchY = motionEvent.getY();
                return super.onTouchEvent(motionEvent);
            });
            setOnClickListener(view -> {
                CellCoord cell = getCellByXY((int) lastTouchX, (int) lastTouchY);
                if (cell != null) parentView.onClick(cell.row, cell.col);
            });
            utils = new AndroidUtils(getContext());
        }

        public CellCoord getCellByXY(int x, int y) {
            int cellSize = parentView.getCellSize();
            int row = (int) ((y - utils.dpToPx(LINE_WIDTH) / 2) / cellSize);
            int col = (int) ((x - utils.dpToPx(LINE_WIDTH) / 2) / cellSize);
            if (row < 0 || row >= getGameParams().getRowCount() || col < 0 || col >= getGameParams().getColCount()) {
                return null;
            }
            return new CellCoord(row, col);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float lineWidth = utils.dpToPx(LINE_WIDTH);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(lineWidth);
            paint.setColor(Color.BLACK);

            canvas.save();
            canvas.translate(utils.dpToPx(LINE_WIDTH) / 2, utils.dpToPx(LINE_WIDTH) / 2);

            if (!isInEditMode()) {
                Game game = getGame();
                int cellSize = parentView.getCellSize();
                int width = cellSize * game.getColCount();
                int height = cellSize * game.getRowCount();

                for (int r = 0; r <= game.getRowCount(); r++) {
                    canvas.drawLine(0, r * cellSize, width, r * cellSize, paint);
                }
                for (int c = 0; c <= game.getColCount(); c++) {
                    canvas.drawLine(c * cellSize, 0, c * cellSize, height, paint);
                }

                for (int r = 0; r < game.getRowCount(); r++) {
                    for (int c = 0; c < game.getColCount(); c++) {
                        if (parentView.isAnimating && parentView.currentPath != null &&
                                !parentView.currentPath.isEmpty() &&
                                r == parentView.currentPath.get(0).row &&
                                c == parentView.currentPath.get(0).col) {
                            continue;
                        }
                        canvas.save();
                        canvas.translate(c * cellSize, r * cellSize);
                        parentView.drawCell(r, c, cellSize, cellSize, canvas);
                        canvas.restore();
                    }
                }
                if (parentView.isAnimating) {
                    parentView.drawMovingBall(canvas, cellSize);
                }

                paint.setColor(Color.parseColor("#FF6F00FF"));
                canvas.drawLine(0, (game.getRowCount() + 1) * cellSize, game.getNextBalls().length * cellSize, (game.getRowCount() + 1) * cellSize, paint);
                for (int c = 0; c <= game.getNextBalls().length; c++) {
                    canvas.drawLine(c * cellSize, game.getRowCount() * cellSize, c * cellSize, (game.getRowCount() + 1) * cellSize, paint);
                }
                for (int n = 0; n < game.getNextBalls().length; n++) {
                    canvas.save();
                    canvas.translate(n * cellSize, game.getRowCount() * cellSize);
                    parentView.drawNextBall(n, cellSize, cellSize, canvas);
                    canvas.restore();
                }
            }
            canvas.restore();
        }

        private Game getGame() { return parentView.game; }
        public GameParams getGameParams() { return parentView.params; }
        void setParentView(GameFieldFragment parentView) { this.parentView = parentView; }
    }

    {
        game.newGame(params);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentGameFieldBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        utils = new AndroidUtils(getContext());
        gameFieldView = Objects.requireNonNull(binding.viewGameField);
        gameFieldView.setParentView(this);

        scoreTextView = binding.scoreTextView;
        timeTextView = binding.timeTextView;

        binding.rulesButton.setOnClickListener(v -> showRulesDialog());
        binding.buttonFirst.setOnClickListener(v -> showRestartConfirmationDialog());

        updateScore();
        startTimer();
    }

    protected void onClick(int row, int col) {
        if (isAnimating) return;

        if (selectedCell == null) {
            selectedCell = new CellCoord(row, col);
            game.leftMouseClick(row, col);
        } else {
            List<CellCoord> path = game.findPath(row, col);
            if (path != null) {
                startMoveAnimation(path);
            } else {
                game.leftMouseClick(row, col);
                selectedCell = new CellCoord(row, col);
            }
        }
        updateView();
        updateScore();
    }

    private void startMoveAnimation(List<CellCoord> path) {
        if (path == null || path.size() < 2) {
            completeMove();
            return;
        }
        isAnimating = true;
        currentPath = path;
        currentSegment = 0;
        animationProgress = 0f;

        animationHandler.post(() -> animateStep(path));
    }

    private void animateStep(List<CellCoord> path) {
        if (!isAnimating) return;

        animationProgress += 0.3f;

        if (animationProgress >= 1.0f) {
            animationProgress = 0f;
            currentSegment++;

            if (currentSegment >= path.size() - 1) {
                completeMove();
                return;
            }
        }

        gameFieldView.invalidate();
        animationHandler.postDelayed(() -> animateStep(path), 16);
    }
    private void completeMove() {
        isAnimating = false;
        if (currentPath != null && currentPath.size() > 1) {
            CellCoord lastCell = currentPath.get(currentPath.size() - 1);
            game.leftMouseClick(lastCell.row, lastCell.col);
        }
        selectedCell = null;
        currentPath = null;

        updateView();
        updateScore();
    }
    private int getCellSize() {
        int cellSize = utils.dpToPxInt(params.getCellSize());
        if (params.isDefaultCellSize()) {
            View rootView = getView();
            if (rootView != null) {
                cellSize = (rootView.getWidth() - utils.dpToPxInt(32)) / game.getColCount();
            }
        }
        return cellSize;
    }
    private Paint paint;
    protected void drawCell(int row, int col, int cellWidth, int cellHeight, Canvas canvas) {
        if (selectedCell != null && selectedCell.row == row && selectedCell.col == col) {
            Paint borderPaint = new Paint();
            borderPaint.setColor(Color.BLACK);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(utils.dpToPx(3));

            canvas.drawRect(0, 0, cellWidth, cellHeight, borderPaint);
        }
        int value = game.getCell(row, col);
        if (value > 0) {
            int size = Math.min(cellWidth, cellHeight);
            drawBall(size, value - 1, canvas);
        }
    }
    protected void drawNextBall(int index, int cellWidth, int cellHeight, Canvas canvas) {
        if (index < game.getNextBalls().length) {
            int size = Math.min(cellWidth, cellHeight);
            drawBall(size, game.getNextBalls()[index] - 1, canvas);
        }
    }
    private void drawMovingBall(Canvas canvas, int cellSize) {
        if (currentPath == null || currentPath.size() < 2 || currentSegment >= currentPath.size() - 1) {
            return;
        }

        CellCoord fromCell = currentPath.get(currentSegment);
        CellCoord toCell = currentPath.get(currentSegment + 1);

        float fromX = fromCell.col * cellSize;
        float fromY = fromCell.row * cellSize;
        float toX = toCell.col * cellSize;
        float toY = toCell.row * cellSize;

        float currentX = fromX + (toX - fromX) * animationProgress;
        float currentY = fromY + (toY - fromY) * animationProgress;

        canvas.save();
        canvas.translate(currentX, currentY);

        int ballColor = game.getCell(currentPath.get(0).row, currentPath.get(0).col);
        if (ballColor > 0) {
            drawBall(cellSize, ballColor - 1, canvas);
        }

        canvas.restore();
    }

    private void drawBall(int size, int color, Canvas canvas) {
        if (paint == null) paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        int center = size / 2;
        int radius = (int) (size * 0.4);

        paint.setColor(COLORS[color]);
        canvas.drawCircle(center, center, radius, paint);

        RadialGradient volumeGradient = new RadialGradient(
                center - radius * 0.3f,
                center - radius * 0.3f,
                radius * 1.2f,
                new int[]{
                        Color.argb(100, 200, 200, 200),
                        Color.argb(30, 150, 150, 150),
                        Color.argb(0, 100, 100, 100),
                        Color.argb(80, 0, 0, 0)
                },
                new float[]{0.0f, 0.2f, 0.5f, 1.0f},
                Shader.TileMode.CLAMP
        );

        paint.setShader(volumeGradient);
        canvas.drawCircle(center, center, radius, paint);

        RadialGradient highlight = new RadialGradient(
                center - radius * 0.2f,
                center - radius * 0.2f,
                radius * 0.5f,
                new int[]{Color.argb(200, 255, 255, 255), Color.argb(0, 255, 255, 255)},
                new float[]{0.0f, 1.0f},
                Shader.TileMode.CLAMP
        );

        paint.setShader(highlight);
        canvas.drawCircle(center, center, radius * 0.7f, paint);
        paint.setShader(null);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(utils.dpToPx(0.5f));
        paint.setColor(Color.DKGRAY);
        canvas.drawCircle(center, center, radius, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void showRulesDialog() {
        new AlertDialog.Builder(getContext())
                .setTitle(R.string.rules_title)
                .setMessage(R.string.rules_message)
                .setPositiveButton(R.string.ok_button, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void showGameOverDialog() {
        long minutes = TimeUnit.MILLISECONDS.toMinutes(elapsedTime);
        long seconds = TimeUnit.MILLISECONDS.toSeconds(elapsedTime) % 60;

        new AlertDialog.Builder(getContext())
                .setTitle(R.string.game_over_title)
                .setMessage(String.format(Locale.getDefault(),
                        "Время: %02d:%02d\nОчки: %d",
                        minutes, seconds, game.getScore()))
                .setPositiveButton(R.string.new_game_button, (dialog, which) -> resetGame())
                .setCancelable(false)
                .show();
    }

    private void showRestartConfirmationDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.restart_title)
                .setMessage(R.string.restart_message)
                .setPositiveButton(R.string.yes_button, (dialog, which) -> resetGame())
                .setNegativeButton(R.string.no_button, null)
                .show();
    }

    private void startTimer() {
        startTime = System.currentTimeMillis();
        timeHandler = new Handler();
        timeRunnable = new Runnable() {
            @Override
            public void run() {
                if (!game.isFinished() && !isAnimating) {
                    elapsedTime = System.currentTimeMillis() - startTime;
                    updateTime();
                    timeHandler.postDelayed(this, 1000);
                }
            }
        };
        timeHandler.postDelayed(timeRunnable, 1000);
    }

    @SuppressLint("StringFormatInvalid")
    private void updateTime() {
        if (timeTextView != null) {
            long seconds = TimeUnit.MILLISECONDS.toSeconds(elapsedTime);
            long minutes = TimeUnit.MILLISECONDS.toMinutes(elapsedTime);
            seconds = seconds - TimeUnit.MINUTES.toSeconds(minutes);
            timeTextView.setText(String.format(Locale.getDefault(),
                    getString(R.string.time_format), minutes, seconds));
        }
    }

    @SuppressLint("StringFormatInvalid")
    private void updateScore() {
        if (scoreTextView != null) {
            scoreTextView.setText(getString(R.string.score_format, game.getScore()));
            if (game.isFinished()) {
                timeHandler.removeCallbacks(timeRunnable);
                showGameOverDialog();
            }
        }
    }

    private void resetGame() {
        if (animationHandler != null) {
            animationHandler.removeCallbacksAndMessages(null);
        }
        isAnimating = false;

        game.newGame(params);
        selectedCell = null;
        elapsedTime = 0;
        startTime = System.currentTimeMillis();
        updateScore();
        updateView();

        if (timeHandler != null) {
            timeHandler.removeCallbacks(timeRunnable);
        }
        startTimer();
    }

    public void updateView() {
        int cellSize = getCellSize();
        gameFieldView.setMinimumWidth(cellSize * game.getRowCount() + utils.dpToPxInt(LINE_WIDTH));
        gameFieldView.setMinimumHeight(cellSize * game.getColCount() + utils.dpToPxInt(LINE_WIDTH));
        gameFieldView.invalidate();
    }

    @Override
    public void onViewStateRestored(Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        try { game = (Game) savedInstanceState.getSerializable("game"); } catch (Exception ignored) {}
        try { params = (GameParams) savedInstanceState.getSerializable("params"); } catch (Exception ignored) {}
        try { startTime = System.currentTimeMillis() - savedInstanceState.getLong("elapsedTime"); } catch (Exception ignored) {}
        updateScore();
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable("game", (Serializable) game);
        outState.putSerializable("params", params);
        outState.putLong("elapsedTime", elapsedTime);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (timeHandler != null) timeHandler.removeCallbacks(timeRunnable);
        if (animationHandler != null) {
            animationHandler.removeCallbacksAndMessages(null);
        }
    }
}