package ru.vsu.cs.course1.game;

import java.util.*;

public class Game {
    private int rowCount = 9;
    private int colCount = 9;
    private int colorsCount = 7;
    private int newBallsCount = 3;
    private int lineLength = 5;

    private Random rnd = new Random();
    public int[][] field;
    private CellCoord selectedCell = new CellCoord(-1, -1);
    private int[] newColors;
    private int score = 0;

    public Game() {
        this(new GameParams());
    }

    public Game(GameParams params) {
        this.rowCount = params.getRowCount();
        this.colCount = params.getColCount();
        this.colorsCount = params.getColorCount();
        this.newBallsCount = params.getNewBallsCount();
        this.lineLength = params.getLineLength();
        this.field = new int[rowCount][colCount];
        this.newColors = new int[newBallsCount];
    }

    public int getScore() {
        return score;
    }

    public int[] getNextBalls() {
        return newColors;
    }

    public void newGame(GameParams params) {
        this.rowCount = params.getRowCount();
        this.colCount = params.getColCount();
        this.colorsCount = params.getColorCount();
        this.newBallsCount = params.getNewBallsCount();
        this.lineLength = params.getLineLength();
        this.field = new int[rowCount][colCount];
        this.newColors = new int[newBallsCount];
        this.score = 0;
        this.selectedCell = new CellCoord(-1, -1);

        for (int r = 0; r < getRowCount(); r++) {
            for (int c = 0; c < getColCount(); c++) {
                field[r][c] = 0;
            }
        }
        genNextBalls();
        putNextBalls();
        genNextBalls();
    }

    public void genNextBalls() {
        for (int i = 0; i < newColors.length; i++) {
            newColors[i] = rnd.nextInt(colorsCount) + 1;
        }
    }

    public int deletedBallsToScore(int deletedCount) {
        return deletedCount * 2;
    }

    public void removeLines() {
        int[][] directions = {{0, 1}, {1, 0}, {1, 1}, {1, -1}};
        boolean[][] deleted = new boolean[getRowCount()][getColCount()];
        for (int r = 0; r < getRowCount(); r++) {
            for (int c = 0; c < getColCount(); c++) {
                if (field[r][c] == 0) continue;
                for (int d = 0; d < directions.length; d++) {
                    int len = 1;
                    for (int i = 1; ; i++) {
                        int r2 = r + directions[d][0] * i;
                        int c2 = c + directions[d][1] * i;
                        if (0 <= r2 && r2 < getRowCount() && 0 <= c2 && c2 < getColCount() &&
                                field[r2][c2] == field[r][c]) {
                            len++;
                        } else {
                            break;
                        }
                    }
                    if (len >= lineLength) {
                        for (int i = 0; i < len; i++) {
                            int r2 = r + directions[d][0] * i;
                            int c2 = c + directions[d][1] * i;
                            deleted[r2][c2] = true;
                        }
                    }
                }
            }
        }
        int deletedCount = 0;
        for (int r = 0; r < getRowCount(); r++) {
            for (int c = 0; c < getColCount(); c++) {
                if (deleted[r][c]) {
                    field[r][c] = 0;
                    deletedCount++;
                }
            }
        }
        if (deletedCount > 0) {
            score += deletedBallsToScore(deletedCount);
        }
    }

    public List<CellCoord> findPath(int toRow, int toCol) {
        if (selectedCell.row < 0 || selectedCell.col < 0) return null;
        if (selectedCell.row == toRow && selectedCell.col == toCol) return null;
        if (field[toRow][toCol] != 0) return null;

        int[][] tempField = new int[getRowCount()][getColCount()];
        for (int r = 0; r < getRowCount(); r++) {
            System.arraycopy(field[r], 0, tempField[r], 0, getColCount());
        }

        tempField[selectedCell.row][selectedCell.col] = -1;
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        CellCoord[][] parent = new CellCoord[getRowCount()][getColCount()];
        Queue<CellCoord> queue = new LinkedList<>();
        queue.add(new CellCoord(selectedCell.row, selectedCell.col));
        parent[selectedCell.row][selectedCell.col] = null;

        while (!queue.isEmpty()) {
            CellCoord current = queue.poll();

            if (current.row == toRow && current.col == toCol) {
                return reconstructPath(parent, current);
            }

            for (int[] d : directions) {
                int newRow = current.row + d[0];
                int newCol = current.col + d[1];
                if (newRow >= 0 && newRow < getRowCount() && newCol >= 0 && newCol < getColCount()) {
                    if (tempField[newRow][newCol] == 0) {
                        tempField[newRow][newCol] = -1;
                        parent[newRow][newCol] = current;
                        queue.add(new CellCoord(newRow, newCol));
                    }
                }
            }
        }
        return null;
    }

    private List<CellCoord> reconstructPath(CellCoord[][] parent, CellCoord end) {
        List<CellCoord> path = new ArrayList<>();
        CellCoord current = end;

        while (current != null) {
            path.add(0, current);
            current = parent[current.row][current.col];
        }
        return path;
    }

    public void putNextBalls() {
        for (int i = 0; i < newColors.length; i++) {
            int emptyCount = getEmptyCount();
            if (emptyCount == 0) return;
            int rndIndex = rnd.nextInt(emptyCount);
            int index = 0;
            out:
            for (int r = 0; r < getRowCount(); r++) {
                for (int c = 0; c < getColCount(); c++) {
                    if (field[r][c] == 0) {
                        if (index == rndIndex) {
                            field[r][c] = newColors[i];
                            break out;
                        } else {
                            index++;
                        }
                    }
                }
            }
            removeLines();
        }
    }

    public void leftMouseClick(int row, int col) {
        if (isFinished()) return;
        if (row < 0 || row >= getRowCount() || col < 0 || col >= getColCount()) return;

        if (field[row][col] == 0) {
            if (selectedCell.col >= 0 && selectedCell.row >= 0) {
                if (findPath(row, col) != null) {
                    field[row][col] = field[selectedCell.row][selectedCell.col];
                    field[selectedCell.row][selectedCell.col] = 0;
                    selectedCell.row = selectedCell.col = -1;
                    removeLines();
                    putNextBalls();
                    genNextBalls();
                }
            }
            return;
        }
        selectedCell.row = row;
        selectedCell.col = col;
    }

    public int getRowCount() {
        return field.length;
    }

    public int getColCount() {
        return field[0].length;
    }

    public int getEmptyCount() {
        int count = 0;
        for (int r = 0; r < getRowCount(); r++) {
            for (int c = 0; c < getColCount(); c++) {
                if (field[r][c] == 0) count++;
            }
        }
        return count;
    }

    public boolean isFinished() {
        return getEmptyCount() == 0;
    }

    public int getCell(int row, int col) {
        return (row < 0 || row >= getRowCount() || col < 0 || col >= getColCount()) ? 0 : field[row][col];
    }
}