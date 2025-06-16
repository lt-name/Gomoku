package cn.craftnext.gomoku.ai;

import cn.craftnext.gomoku.entity.GomokuChessboardEntity;

/**
 * @author LT_Name
 */
public class HardAI extends MediumAI {

    private static final int MAX_DEPTH = 4;

    private static final double DEFENSE_WEIGHT = 1.5;

    public HardAI(GomokuChessboardEntity chessboardEntity) {
        super(chessboardEntity);
    }

    @Override
    public int getLevel() {
        return 2;
    }

    @Override
    public int[] findBestMove() {
        return super.findBestMove();
    }

}
