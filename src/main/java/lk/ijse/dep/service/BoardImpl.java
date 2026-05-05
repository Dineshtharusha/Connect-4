package lk.ijse.dep.service;
public class BoardImpl implements Board {
    private final Piece[][] pieces;
    protected  final BoardUI boardUI;
    public BoardImpl(BoardUI boardUI) {
        this.boardUI = boardUI;
        pieces = new Piece[NUM_OF_COLS][NUM_OF_ROWS];
        for (int col = 0; col < NUM_OF_COLS; col++) {
            for (int row = 0; row < NUM_OF_ROWS; row++) {
                pieces[col][row] = Piece.EMPTY;
            }
        }
    }
    @Override
    public BoardUI getBoardUI() {
        return boardUI;
    }
    @Override
    public int findNextAvailableSpot(int col) {
        for (int row = 0; row < NUM_OF_ROWS; row++) {
            if (pieces[col][row] == Piece.EMPTY) {
                return row;
            }
        }
        return -1;
    }
    @Override
    public boolean isLegalMove(int col) {
        return findNextAvailableSpot(col) != -1;
    }
    @Override
    public boolean existLegalMoves() {
        for (int col = 0; col < NUM_OF_COLS; col++) {
            if (isLegalMove(col)) {
                return true;
            }
        }
        return false;
    }
    @Override
    public void updateMove(int col, Piece move) {
        int row = findNextAvailableSpot(col);
        if (row != -1) {
            pieces[col][row] = move;
        }
    }
    @Override
    public void updateMove(int col, int row, Piece move) {
        pieces[col][row] = move;
    }
    @Override
    public Winner findWinner() {
        // Horizontal wins
        for (int row = 0; row < NUM_OF_ROWS; row++) {
            for (int col = 0; col <= NUM_OF_COLS - 4; col++) {
                Piece p = pieces[col][row];
                if (p == Piece.EMPTY) continue;
                boolean win = true;
                for (int k = 1; k < 4; k++) {
                    if (pieces[col + k][row] != p) {
                        win = false;
                        break;
                    }
                }
                if (win) {
                    return new Winner(p, col, row, col + 3, row);
                }
            }
        }
        // Vertical wins
        for (int col = 0; col < NUM_OF_COLS; col++) {
            for (int row = 0; row <= NUM_OF_ROWS - 4; row++) {
                Piece p = pieces[col][row];
                if (p == Piece.EMPTY) continue;
                boolean win = true;
                for (int k = 1; k < 4; k++) {
                    if (pieces[col][row + k] != p) {
                        win = false;
                        break;
                    }
                }
                if (win) {
                    return new Winner(p, col, row, col, row + 3);
                }
            }
        }
        return new Winner(Piece.EMPTY);
    }
}