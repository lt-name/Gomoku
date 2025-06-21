package cn.craftnext.gomoku.ai;

import cn.craftnext.gomoku.entity.GomokuBasePieceEntity;
import cn.craftnext.gomoku.entity.GomokuChessboardEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class EasyAI extends BaseAI {

    private static final int FIVE = 10000;
    private static final int OPEN_FOUR = 1000;
    private static final int FOUR = 500;
    private static final int OPEN_THREE = 300;
    private static final int THREE = 100;

    public EasyAI(GomokuChessboardEntity chessboardEntity) {
        super(chessboardEntity);
    }

    @Override
    public int getLevel() {
        return 0;
    }

    @Override
    public String getName() {
        return "简单";
    }

    public int[] findBestMove() {
        this.updateBoard();

        int bestScore = -1;
        List<int[]> bestMoves = new ArrayList<>();

        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (board[i][j] != null) continue;

                if (!hasNeighbor(i, j)) continue;

                board[i][j] = this.temporaryWhitePiece;
                int attackScore = evaluatePosition(i, j, aiPlayer);
                board[i][j] = null;

                board[i][j] = this.temporaryBlackPiece;
                int defenseScore = evaluatePosition(i, j, humanPlayer);
                board[i][j] = null;

                int score = (int) (attackScore + (defenseScore * 0.75));

                if (score >= bestScore && ThreadLocalRandom.current().nextDouble() > 0.1) {
                    if (score > bestScore) {
                        bestScore = score;
                        bestMoves.clear();
                    }
                    bestMoves.add(new int[]{i, j});
                }
            }
        }

        if (bestMoves.isEmpty()) {
            int center = boardSize / 2;
            return new int[]{center, center};
        }

        return bestMoves.get(ThreadLocalRandom.current().nextInt(bestMoves.size()));
    }
    
    private boolean hasNeighbor(int row, int col) {
        for (int i = Math.max(0, row - 1); i <= Math.min(boardSize - 1, row + 1); i++) {
            for (int j = Math.max(0, col - 1); j <= Math.min(boardSize - 1, col + 1); j++) {
                if (i == row && j == col) continue;
                if (board[i][j] != null) return true;
            }
        }
        return false;
    }
    
    private int evaluatePosition(int row, int col, int player) {
        int score = 0;

        for (int[] dir : GomokuChessboardEntity.DIRECTIONS) {
            int count = 1; // 当前位置已有一个棋子
            int emptyCount = 0;

            for (int i = 1; i < 5; i++) {
                int newRow = row + dir[0] * i;
                int newCol = col + dir[1] * i;
                
                if (newRow < 0 || newRow >= boardSize || newCol < 0 || newCol >= boardSize) {
                    break;
                }
                
                GomokuBasePieceEntity cell = board[newRow][newCol];
                if (cell == null) {
                    emptyCount++;
                    break;
                } else if (cell.getType() == player) {
                    count++;
                } else {
                    break;
                }
            }

            for (int i = 1; i < 5; i++) {
                int newRow = row - dir[0] * i;
                int newCol = col - dir[1] * i;
                
                if (newRow < 0 || newRow >= boardSize || newCol < 0 || newCol >= boardSize) {
                    break;
                }
                
                GomokuBasePieceEntity cell = board[newRow][newCol];
                if (cell == null) {
                    emptyCount++;
                    break;
                } else if (cell.getType() == player) {
                    count++;
                } else {
                    break;
                }
            }

            if (count >= 5) {
                score += FIVE;
            } else if (count == 4) {
                if (emptyCount == 2) {
                    score += OPEN_FOUR;
                } else {
                    score += FOUR;
                }
            } else if (count == 3) {
                if (emptyCount == 2) {
                    score += OPEN_THREE;
                } else {
                    score += THREE;
                }
            }
        }
        
        return score;
    }
}
