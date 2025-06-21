package cn.craftnext.gomoku.ai;

import cn.craftnext.gomoku.entity.GomokuBasePieceEntity;
import cn.craftnext.gomoku.entity.GomokuBlackPieceEntity;
import cn.craftnext.gomoku.entity.GomokuChessboardEntity;
import cn.craftnext.gomoku.entity.GomokuWhitePieceEntity;
import cn.nukkit.entity.Entity;

/**
 * @author LT_Name
 */
public abstract class BaseAI {

    private String name;

    protected final GomokuChessboardEntity chessboardEntity;

    protected final int boardSize = 15;
    protected GomokuBasePieceEntity[][] board;
    protected final int aiPlayer;
    protected final int humanPlayer;

    protected GomokuBasePieceEntity temporaryBlackPiece;
    protected GomokuBasePieceEntity temporaryWhitePiece;

    public BaseAI(GomokuChessboardEntity chessboardEntity) {
        this.chessboardEntity = chessboardEntity;

        this.board =  new GomokuBasePieceEntity[this.boardSize][this.boardSize];

        this.temporaryBlackPiece = new GomokuBlackPieceEntity(chessboardEntity.getChunk(), Entity.getDefaultNBT(chessboardEntity));
        this.temporaryWhitePiece = new GomokuWhitePieceEntity(chessboardEntity.getChunk(), Entity.getDefaultNBT(chessboardEntity));

        this.aiPlayer = this.temporaryWhitePiece.getType();
        this.humanPlayer = this.temporaryBlackPiece.getType();
    }

    public final String getName() {
        if (this.name == null) {
            this.name = AIManager.getAIName(this.getClass());
        }
        return this.name;
    }

    protected void updateBoard() {
        this.board = this.chessboardEntity.getPieces();
    }

    public abstract int[] findBestMove();

    public void close() {
        this.board = null;
        if (this.temporaryBlackPiece != null) {
            this.temporaryBlackPiece.close();
            this.temporaryBlackPiece = null;
        }
        if (this.temporaryWhitePiece != null) {
            this.temporaryWhitePiece.close();
            this.temporaryWhitePiece = null;
        }
    }

}
