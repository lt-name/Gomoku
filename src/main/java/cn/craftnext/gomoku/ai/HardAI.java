package cn.craftnext.gomoku.ai;

import cn.craftnext.gomoku.entity.GomokuBasePieceEntity;
import cn.craftnext.gomoku.entity.GomokuChessboardEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;

/**
 * @author LT_Name
 */
public class HardAI extends MediumAI {

    private static final int MAX_DEPTH = 3;
    private static final double DEFENSE_WEIGHT = 1.5;

    private final ExecutorService executorService = Executors.newFixedThreadPool(Math.max(4, Runtime.getRuntime().availableProcessors()/2));


    public HardAI(GomokuChessboardEntity chessboardEntity) {
        super(chessboardEntity);
    }

    @Override
    public int getLevel() {
        return 2;
    }

    @Override
    public String getName() {
        return "困难";
    }

    @Override
    public int[] findBestMove() {
        this.updateBoard();

        // AI是否有必胜的位置
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (isEmpty(board, i, j)) {
                    board[i][j] = this.temporaryWhitePiece;
                    if (checkWin(board, i, j, this.temporaryWhitePiece.getType())) {
                        board[i][j] = null;
                        return new int[]{i, j};
                    }
                    board[i][j] = null;
                }
            }
        }

        // 玩家是否有必胜的位置
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (isEmpty(board, i, j)) {
                    board[i][j] = this.temporaryBlackPiece;
                    if (checkWin(board, i, j, this.temporaryBlackPiece.getType())) {
                        board[i][j] = null;
                        return new int[]{i, j};
                    }
                    board[i][j] = null;
                }
            }
        }

        // clone 一个新的棋盘，避免修改原始棋盘
        GomokuBasePieceEntity[][] board = this.chessboardEntity.getPieces().clone();
        int[] bestMove = null;
        int bestScore = Integer.MIN_VALUE;
        int alpha = Integer.MIN_VALUE;

        Set<int[]> candidatePositions = getCandidatePositions(board, this.moveHistory);

        List<CompletableFuture<MoveScore>> futures = candidatePositions.parallelStream()
                .map(pos -> CompletableFuture.supplyAsync(() -> {
                    GomokuBasePieceEntity[][] newBoard = cloneBoard(board);
                    int row = pos[0], col = pos[1];
                    newBoard[row][col] = this.temporaryWhitePiece;
                    int score = minimax(newBoard, MAX_DEPTH - 1, false, Integer.MIN_VALUE, Integer.MAX_VALUE);
                    return new MoveScore(pos, score);
                }, executorService).exceptionally(e -> {
                    e.printStackTrace();
                    return null;
                }))
                .toList();


        List<MoveScore> moveScores = futures.stream()
                .map(CompletableFuture::join)
                .toList();
        ArrayList<MoveScore> topMoveScores = new ArrayList<>();
        for (MoveScore moveScore : moveScores) {
            if (moveScore.score >= bestScore) {
                if (moveScore.score > bestScore) {
                    topMoveScores.clear();
                    bestScore = moveScore.score;
                }
                topMoveScores.add(moveScore);
            }
        }
        return topMoveScores.get(ThreadLocalRandom.current().nextInt(topMoveScores.size())).move;
    }

    private GomokuBasePieceEntity[][] cloneBoard(GomokuBasePieceEntity[][] board) {
        GomokuBasePieceEntity[][] clone = new GomokuBasePieceEntity[board.length][];
        for (int i = 0; i < board.length; i++) {
            clone[i] = board[i].clone();
        }
        return clone;
    }


    private int minimax(GomokuBasePieceEntity[][] board, int depth, boolean isMaximizing, int alpha, int beta) {
        if (depth == 0 || isGameOver(board)) {
            return evaluateBoard(board);
        }

        if (isMaximizing) {
            int maxEval = Integer.MIN_VALUE;
            Set<int[]> candidatePositions = getCandidatePositions(board, getMoveHistory(board));

            for (int[] pos : candidatePositions) {
                int row = pos[0];
                int col = pos[1];
                if (board[row][col] == null) {
                    board[row][col] = this.temporaryWhitePiece;
                    int eval = minimax(board, depth - 1, false, alpha, beta);
                    board[row][col] = null; // 回溯
                    maxEval = Math.max(maxEval, eval);
                    alpha = Math.max(alpha, eval);
                    if (beta <= alpha) {
                        break; // β 剪枝
                    }
                }
            }
            return maxEval;
        } else {
            int minEval = Integer.MAX_VALUE;
            Set<int[]> candidatePositions = getCandidatePositions(board, getMoveHistory(board));

            for (int[] pos : candidatePositions) {
                int row = pos[0];
                int col = pos[1];
                if (board[row][col] == null) {
                    board[row][col] = this.temporaryBlackPiece;
                    int eval = minimax(board, depth - 1, true, alpha, beta);
                    board[row][col] = null; // 回溯
                    minEval = Math.min(minEval, eval);
                    beta = Math.min(beta, eval);
                    if (beta <= alpha) {
                        break; // α 剪枝
                    }
                }
            }
            return minEval;
        }
    }

    public List<int[]> getMoveHistory(GomokuBasePieceEntity[][] board) {
        ArrayList<int[]> cacheMoveHistory = new ArrayList<>();
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (this.board[i][j] != null) {
                    cacheMoveHistory.add(new int[]{i, j});
                }
            }
        }
        return cacheMoveHistory;
    }

    private boolean isGameOver(GomokuBasePieceEntity[][] board) {
        boolean hasEmpty = false;
        for (int i = 0; i < board.length; i++) {
            for (int j = 0; j < board[i].length; j++) {
                if (board[i][j] != null) {
                    hasEmpty = true;
                    if (checkWin(board, i, j, board[i][j].getType())) {
                        return true;
                    }
                }
            }
        }
        return !hasEmpty;
    }

    private int evaluateBoard(GomokuBasePieceEntity[][] board) {
        //this.getMoveHistory(board);
        int aiScore = 0;
        int humanScore = 0;

        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (board[i][j] == null) {
                    // 评估 AI 在该位置落子的分数
                    aiScore += evaluatePosition(board, i, j, this.temporaryWhitePiece);
                    // 评估玩家在该位置落子的分数
                    humanScore += evaluatePosition(board, i, j, this.temporaryBlackPiece);
                }
            }
        }

        // 综合得分，AI 得分减去人类得分乘以防守权重
        return aiScore - (int) (humanScore * DEFENSE_WEIGHT);
    }

    private static class MoveScore {
        int[] move;
        int score;

        MoveScore(int[] move, int score) {
            this.move = move;
            this.score = score;
        }
    }

    @Override
    public void close() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(800, TimeUnit.MILLISECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        super.close();
    }

}
