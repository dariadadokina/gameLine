package ru.vsu.cs.course1.game;

import java.io.Serializable;

/**
 * Класс для хранения параметров игры
 */
public class GameParams implements Serializable {
    private int rowCount = 9;
    private int colCount = 9;
    private int colorCount = 7;
    private int newBallsCount = 3;
    private int lineLength = 5;
    private boolean defaultCellSize = true;
    private int cellSize = 30;  // dp
    private float lineWidth = 1; // dp
    private int nextBallsSize = 30; // dp


    public GameParams() {
    }
    public GameParams(int rowCount, int colCount, int colorCount, int newBallsCount, int lineLength) {
        this.rowCount = rowCount;
        this.colCount = colCount;
        this.colorCount = colorCount;
        this.newBallsCount = newBallsCount;
        this.lineLength = lineLength;
    }

    /**
     * @return the colCount
     */
    public int getColCount() {
        return colCount;
    }

    /**
     * @param colCount the colCount to set
     */
    public void setColCount(int colCount) {
        this.colCount = colCount;
    }

    /**
     * @return the rowCount
     */
    public int getRowCount() {
        return rowCount;
    }

    /**
     * @param rowCount the rowCount to set
     */
    public void setRowCount(int rowCount) {
        this.rowCount = rowCount;
    }

    /**
     * @return the colorCount
     */
    public int getColorCount() {
        return colorCount;
    }

    /**
     * @param colorCount the colorCount to set
     */
    public void setColorCount(int colorCount) {
        this.colorCount = colorCount;
    }

    public int getNewBallsCount() {
        return newBallsCount;
    }

    public int getLineLength() {
        return lineLength;
    }

    /**
     * @return the defaultCellSize
     */
    public boolean isDefaultCellSize() {
        return defaultCellSize;
    }

    /**
     * @param defaultCellSize the defaultCellSize to set
     */
    public void setDefaultCellSize(boolean defaultCellSize) {
        this.defaultCellSize = defaultCellSize;
    }

    /**
     * @return the cellSize
     */
    public int getCellSize() {
        return cellSize;
    }

    /**
     * @param cellSize the cellSize to set
     */
    public void setCellSize(int cellSize) {
        this.cellSize = cellSize;
    }

    public float getLineWidth() {
        return lineWidth;
    }

    public void setLineWidth(float lineWidth) {
        this.lineWidth = lineWidth;
    }

    public int getNextBallsSize() {
        return nextBallsSize;
    }

    public void setNextBallsSize(int nextBallsSize) {
        this.nextBallsSize = nextBallsSize;
    }
}