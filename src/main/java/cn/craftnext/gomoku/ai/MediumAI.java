package cn.craftnext.gomoku.ai;

import cn.craftnext.gomoku.entity.GomokuBasePieceEntity;
import cn.craftnext.gomoku.entity.GomokuChessboardEntity;
import cn.craftnext.gomoku.utils.Utils;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class MediumAI extends BaseAI { //

    protected static final int SCORE_FIVE = 100000;     // 连五
    protected static final int SCORE_FOUR = 10000;      // 连四
    protected static final int SCORE_BLOCKED_FOUR = 1000; // 冲四
    protected static final int SCORE_THREE = 1001;      // 连三
    protected static final int SCORE_BLOCKED_THREE = 100; // 眠三
    protected static final int SCORE_TWO = 100;         // 连二
    protected static final int SCORE_BLOCKED_TWO = 10;  // 眠二

    protected List<int[]> moveHistory = new LinkedList<>();
    
    public MediumAI(GomokuChessboardEntity chessboardEntity) {
        super(chessboardEntity);
    }

    @Override
    public int getLevel() {
        return 1;
    }

    @Override
    public String getName() {
        return "中等";
    }

    @Override
    protected void updateBoard() {
        super.updateBoard();

        this.moveHistory.clear();
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (this.board[i][j] != null) {
                    this.moveHistory.add(new int[]{i, j});
                }
            }
        }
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

        Set<int[]> candidatePositions = getCandidatePositions(board, moveHistory);
        int bestScore = Integer.MIN_VALUE;
        int[] bestMove = null;

        for (int[] pos : candidatePositions) {
            int row = pos[0], col = pos[1];

            // 评估AI在这个位置落子的分数
            int aiScore = evaluatePosition(board, row, col, this.temporaryWhitePiece);

            // 评估玩家在这个位置落子的分数
            int playerScore = evaluatePosition(board, row, col, this.temporaryBlackPiece) * 11 / 10;

            int score = Math.max(aiScore, playerScore);

            if (score > bestScore ||
                    (score == bestScore && ThreadLocalRandom.current().nextBoolean())) {
                bestScore = score;
                bestMove = new int[]{row, col};
            }
        }

        if (bestMove == null) {
            List<int[]> emptyPositions = new ArrayList<>();
            for (int i = 0; i < boardSize; i++) {
                for (int j = 0; j < boardSize; j++) {
                    if (board[i][j] == null) {
                        emptyPositions.add(new int[]{i, j});
                    }
                }
            }
            if (!emptyPositions.isEmpty()) {
                bestMove = emptyPositions.get(ThreadLocalRandom.current().nextInt(emptyPositions.size()));
            } else {
                bestMove = new int[]{boardSize / 2, boardSize / 2}; // 默认中心位置
            }
        }

        return bestMove;
    }

    protected boolean isEmpty(GomokuBasePieceEntity[][] board, int row, int col) {
        return row >= 0 && row < boardSize &&
                col >= 0 && col < boardSize &&
                board[row][col] == null;
    }

    public boolean checkWin(GomokuBasePieceEntity[][] board, int row, int col, int player) {
        return Utils.checkWin(board, row, col, player) != null;
    }

    protected int evaluateLine(GomokuBasePieceEntity[][] board, int row, int col, int dx, int dy, GomokuBasePieceEntity player) {
        int count = 1;
        int blocked = 0;

        for (int i = 1; i < 5; i++) {
            int r = row + i * dy;
            int c = col + i * dx;
            if (r < 0 || r >= boardSize || c < 0 || c >= boardSize) {
                blocked++;
                break;
            }
            if (board[r][c] != null) {
                if (board[r][c].getType() != player.getType()) {
                    blocked++;
                    break;
                }
                count++;
            }
        }

        // 反向检查
        for (int i = 1; i < 5; i++) {
            int r = row - i * dy;
            int c = col - i * dx;
            if (r < 0 || r >= boardSize || c < 0 || c >= boardSize) {
                blocked++;
                break;
            }
            if (board[r][c] != null) {
                if (board[r][c].getType() != player.getType()) {
                    blocked++;
                    break;
                }
                count++;
            }
        }

        if (count >= 5) {
            return SCORE_FIVE;
        } else if (count == 4) {
            return blocked == 0 ? SCORE_FOUR : SCORE_BLOCKED_FOUR;
        } else if (count == 3) {
            return blocked == 0 ? SCORE_THREE : SCORE_BLOCKED_THREE;
        } else if (count == 2) {
            return blocked == 0 ? SCORE_TWO : SCORE_BLOCKED_TWO;
        }
        return 0;
    }

    /**
     * 评估一个位置的分数
     */
    protected int evaluatePosition(GomokuBasePieceEntity[][] board, int row, int col, GomokuBasePieceEntity player) {
        if (!isEmpty(board, row, col)) {
            return 0;
        }

        board[row][col] = player;
        int score = 0;
        int[][] directions = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};

        int count = 0;
        for (int[] dir : directions) {
            int evaluated = evaluateLine(board, row, col, dir[0], dir[1], player);
            if (evaluated == SCORE_THREE) {
                count++;
            }
            score += evaluated;
        }

        if (count >= 2) {
            score += 5000; //双连三额外加分
        }

        board[row][col] = null;
        return score;
    }

    /**
     * 获取候选位置
     */
    protected Set<int[]> getCandidatePositions(GomokuBasePieceEntity[][] board, List<int[]> moveHistory) {
        Set<int[]> positions = new HashSet<>();

        if (moveHistory.isEmpty()) {
            positions.add(new int[]{boardSize / 2, boardSize / 2});
            return positions;
        }

        for (int[] move : moveHistory) {
            int row = move[0], col = move[1];
            for (int i = -2; i <= 2; i++) {
                for (int j = -2; j <= 2; j++) {
                    int r = row + i;
                    int c = col + j;
                    if (r >= 0 && r < boardSize && c >= 0 && c < boardSize &&
                            board[r][c] == null) {
                        positions.add(new int[]{r, c});
                    }
                }
            }
        }

        return positions;
    }

}
