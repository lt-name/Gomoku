package cn.craftnext.gomoku.utils;

import cn.craftnext.gomoku.entity.GomokuBasePieceEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * @author LT_Name
 */
public class Utils {

    public static final int[][] DIRECTIONS = {
            {1, 0},  // 水平
            {0, 1},  // 垂直
            {1, 1},  // 主对角线
            {1, -1}  // 副对角线
    };

    private Utils() {
        throw new UnsupportedOperationException();
    }

    public static boolean isBoardFull(GomokuBasePieceEntity[][] pieces) {
        for (GomokuBasePieceEntity[] piece : pieces) {
            for (GomokuBasePieceEntity gomokuBasePieceEntity : piece) {
                if (gomokuBasePieceEntity == null) {
                    return false;
                }
            }
        }
        return true;
    }

    @Nullable
    public static List<int[]> checkWin(GomokuBasePieceEntity[][] pieces, int nowX, int nowZ) {
        return checkWin(pieces, nowX, nowZ, -1);
    }

    @Nullable
    public static List<int[]> checkWin(GomokuBasePieceEntity[][] pieces, int nowX, int nowZ, int player) {
        GomokuBasePieceEntity nowEntity = pieces[nowX][nowZ];
        ArrayList<int[]> list = new ArrayList<>(6);
        if (player == -1) {
            player = nowEntity.getType();
        }
        for (int[] dir : DIRECTIONS) {
            int count = 1;

            // 向一个方向延伸
            for (int i = 1; i < 5; i++) {
                int newRow = nowX + dir[0] * i;
                int newCol = nowZ + dir[1] * i;

                if (isValidPosition(newRow, newCol, pieces) && pieces[newRow][newCol].getType() == player) {
                    count++;
                    list.add(new int[]{newRow, newCol});
                } else {
                    break;
                }
            }

            // 向相反方向延伸
            for (int i = 1; i < 5; i++) {
                int newRow = nowX - dir[0] * i;
                int newCol = nowZ - dir[1] * i;

                if (isValidPosition(newRow, newCol, pieces) && pieces[newRow][newCol].getType() == player) {
                    count++;
                    list.add(new int[]{newRow, newCol});
                } else {
                    break;
                }
            }


            if (count >= 5) {
                list.add(new int[]{nowX, nowZ});
                return list;
            } else {
                list.clear();
            }
        }
        return null;
    }

    private static boolean isValidPosition(int x, int y, GomokuBasePieceEntity[][] pieces) {
        return x >= 0 && x < 15 && y >= 0 && y < 15 && pieces[x][y] != null;
    }

}
