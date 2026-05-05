
package lk.ijse.dep.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;


public class AiPlayer extends Player {

    private static final int SIMULATION_COUNT = 1000; // iterations count

    private final Random random = new Random();

    public AiPlayer(Board board) {
        super(board);
    }

    @Override
    public void movePiece(int ignored) {
        // Immediate winning move for AI
        Piece[][] current = copyBoard(getBoardPieces());
        List<Integer> legal = getLegalMoves(current);
        for (int m : legal) {
            Piece[][] sim = copyBoard(current);
            simulateMove(sim, m, Piece.GREEN);
            if (checkWinner(sim, Piece.GREEN)) {
                if (board.isLegalMove(m)) {
                    board.updateMove(m, Piece.GREEN);
                    // update UI and notify winner/draw
                    board.getBoardUI().update(m, false);
                    Winner w = board.findWinner();
                    if (w.getWinningPiece() != Piece.EMPTY) {
                        board.getBoardUI().notifyWinner(w);
                    } else if (!board.existLegalMoves()) {
                        board.getBoardUI().notifyWinner(new Winner(Piece.EMPTY));
                    }
                    return;
                }
            }
        }

        // if opponent can win next block that column
        for (int m : legal) {
            Piece[][] sim = copyBoard(current);
            simulateMove(sim, m, Piece.BLUE);
            if (checkWinner(sim, Piece.BLUE)) {
                if (board.isLegalMove(m)) {
                    board.updateMove(m, Piece.GREEN);
                    // update UI and check for winner/draw
                    board.getBoardUI().update(m, false);
                    Winner w = board.findWinner();
                    if (w.getWinningPiece() != Piece.EMPTY) {
                        board.getBoardUI().notifyWinner(w);
                    } else if (!board.existLegalMoves()) {
                        board.getBoardUI().notifyWinner(new Winner(Piece.EMPTY));
                    }
                    return;
                }
            }
        }

        //  Use MCTS as fallback
        int bestMove = findBestMove();
        if (bestMove == -1 && !legal.isEmpty()) {
            bestMove = legal.get(random.nextInt(legal.size()));
        }
        if (bestMove != -1 && board.isLegalMove(bestMove)) {
            board.updateMove(bestMove, Piece.GREEN);
            // update UI and notify as HumanPlayer does
            board.getBoardUI().update(bestMove, false);
            Winner w = board.findWinner();
            if (w.getWinningPiece() != Piece.EMPTY) {
                board.getBoardUI().notifyWinner(w);
            } else if (!board.existLegalMoves()) {
                board.getBoardUI().notifyWinner(new Winner(Piece.EMPTY));
            }
        }
    }

    private int findBestMove() {
        Piece[][] state = copyBoard(getBoardPieces());
        List<Integer> legalMoves = getLegalMoves(state);

        int bestMove = -1;
        double bestWinRate = -1.0;

        // Monte Carlo Simulation for each move
        for (int move : legalMoves) {
            int wins = 0;
            int plays = 0;

            // Simulate random playouts
            for (int i = 0; i < SIMULATION_COUNT; i++) {
                Piece[][] simBoard = copyBoard(state);
                simulateMove(simBoard, move, Piece.GREEN);
                Winner result = randomPlayout(simBoard, Piece.BLUE);

                if (result.getWinningPiece() == Piece.GREEN) wins++;
                plays++;
            }

            double winRate = (double) wins / plays;
            if (winRate > bestWinRate) {
                bestWinRate = winRate;
                bestMove = move;
            }
        }

        // fallback
        if (bestMove == -1 && !legalMoves.isEmpty()) {
            bestMove = legalMoves.get(random.nextInt(legalMoves.size()));
        }

        return bestMove;
    }

    //  Monte Carlo Simulation Helpers 

    private Winner randomPlayout(Piece[][] simBoard, Piece currentPlayer) {
        Piece player = currentPlayer;

        while (true) {
            List<Integer> legalMoves = getLegalMoves(simBoard);
            if (legalMoves.isEmpty()) return new Winner(Piece.EMPTY);

            int move = legalMoves.get(random.nextInt(legalMoves.size()));
            simulateMove(simBoard, move, player);

            if (checkWinner(simBoard, player)) {
                return new Winner(player);
            }

            // switch turns
            player = (player == Piece.GREEN) ? Piece.BLUE : Piece.GREEN;
        }
    }

    private void simulateMove(Piece[][] simBoard, int col, Piece piece) {
        for (int r = 0; r < Board.NUM_OF_ROWS; r++) {
            if (simBoard[col][r] == Piece.EMPTY) {
                simBoard[col][r] = piece;
                break;
            }
        }
    }

    private List<Integer> getLegalMoves(Piece[][] boardState) {
        List<Integer> moves = new ArrayList<>();
        for (int c = 0; c < Board.NUM_OF_COLS; c++) {
            if (boardState[c][Board.NUM_OF_ROWS - 1] == Piece.EMPTY) {
                moves.add(c);
            }
        }
        return moves;
    }

    private Piece[][] copyBoard(Piece[][] original) {
        Piece[][] copy = new Piece[Board.NUM_OF_COLS][Board.NUM_OF_ROWS];
        for (int c = 0; c < Board.NUM_OF_COLS; c++) {
            // Use System.arraycopy to perform an efficient row copy instead of manual element copying
            System.arraycopy(original[c], 0, copy[c], 0, Board.NUM_OF_ROWS);
        }
        return copy;
    }

 
    private Piece[][] getBoardPieces() {
        if (board instanceof BoardImpl) {
            try {
                java.lang.reflect.Field piecesField = BoardImpl.class.getDeclaredField("pieces");
                piecesField.setAccessible(true);
                Piece[][] orig = (Piece[][]) piecesField.get(board);

                // defensive copy to avoid exposing internal array
                Piece[][] copy = new Piece[Board.NUM_OF_COLS][Board.NUM_OF_ROWS];
                for (int c = 0; c < Board.NUM_OF_COLS; c++) {
                    System.arraycopy(orig[c], 0, copy[c], 0, Board.NUM_OF_ROWS);
                }
                return copy;
            } catch (NoSuchFieldException | IllegalAccessException ex) {
                // if reflection fails, fall through to return an empty board snapshot
            }
        }
        Piece[][] empty = new Piece[Board.NUM_OF_COLS][Board.NUM_OF_ROWS];
        for (int c = 0; c < Board.NUM_OF_COLS; c++) {
            for (int r = 0; r < Board.NUM_OF_ROWS; r++) {
                empty[c][r] = Piece.EMPTY;
            }
        }
        return empty;
    }

    private boolean checkWinner(Piece[][] b, Piece p) {
        int R = Board.NUM_OF_ROWS, C = Board.NUM_OF_COLS;

        // Horizontal
        for (int r = 0; r < R; r++) {
            for (int c = 0; c <= C - 4; c++) {
                if (b[c][r] == p && b[c + 1][r] == p && b[c + 2][r] == p && b[c + 3][r] == p)
                    return true;
            }
        }

        // Vertical
        for (int c = 0; c < C; c++) {
            for (int r = 0; r <= R - 4; r++) {
                if (b[c][r] == p && b[c][r + 1] == p && b[c][r + 2] == p && b[c][r + 3] == p)
                    return true;
            }
        }

       

        return false;
    }
}
