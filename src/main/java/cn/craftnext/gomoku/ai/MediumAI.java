package cn.craftnext.gomoku.ai;

import cn.craftnext.gomoku.entity.GomokuBasePieceEntity;
import cn.craftnext.gomoku.entity.GomokuChessboardEntity;
import cn.craftnext.gomoku.utils.Utils;

import java.util.concurrent.ThreadLocalRandom;

import static cn.craftnext.gomoku.ai.GomokuPosition.*;

public class MediumAI extends BaseAI {

    public MediumAI(GomokuChessboardEntity chessboardEntity) {
        super(chessboardEntity);
    }

    @Override
    public int[] findBestMove() {
        updateBoard();
        GomokuPosition position = new GomokuPosition(boardSize);
        GomokuBasePieceEntity[][] pieces = board;
        for (int row = 0; row < boardSize; row++) {
            for (int col = 0; col < boardSize; col++) {
                GomokuBasePieceEntity piece = pieces[row][col];
                if (piece != null) {
                    position.play(position.index(row, col), piece.getType() == aiPlayer ? AI : OPPONENT);
                }
            }
        }
        int move = chooseMove(position);
        return move == NO_MOVE ? null : new int[]{move / boardSize, move % boardSize};
    }

    int chooseMove(GomokuPosition position) {
        return bestMove(position);
    }

    static int bestMove(GomokuPosition position) {
        int bestScore = Integer.MIN_VALUE;
        int best = NO_MOVE;
        int ties = 0;
        for (int move = 0; move < position.area; move++) {
            if (!position.empty(move)) {
                continue;
            }
            int attack = position.score(move, AI);
            int defense = position.score(move, OPPONENT);
            if (attack >= FIVE) {
                return move;
            }
            int score = attack + defense * 11 / 10;
            if (defense >= FIVE) {
                score = FIVE;
            } else if (attack >= OPEN_FOUR) {
                score = FIVE / 2;
            } else if (score == 0) {
                score = -position.distanceToCenter(move);
            }
            if (score > bestScore) {
                bestScore = score;
                best = move;
                ties = 1;
            } else if (score == bestScore && ThreadLocalRandom.current().nextInt(++ties) == 0) {
                best = move;
            }
        }
        return best;
    }

    public boolean checkWin(GomokuBasePieceEntity[][] board, int row, int col, int player) {
        return Utils.checkWin(board, row, col, player) != null;
    }

}
