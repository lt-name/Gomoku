package cn.craftnext.gomoku.ai;

import cn.craftnext.gomoku.utils.Utils;

/** 一次决策独占的棋盘。每个空点缓存双方落在此处的棋形分。 */
final class GomokuPosition {
    static final int EMPTY = 0;
    static final int AI = 1;
    static final int OPPONENT = 2;
    static final int NO_MOVE = -1;

    static final int FIVE = 1_000_000;
    static final int OPEN_FOUR = 100_000;
    static final int FOUR_THREE = 30_000;
    static final int FOUR = 12_000;
    static final int DOUBLE_THREE = 6_000;
    static final int THREE = 1_000;
    private static final int BLOCKED_THREE = 150;
    private static final int TWO = 60;
    private static final int BLOCKED_TWO = 10;

    private static final int RADIUS = 4;
    private static final int WALL = 3;
    private static final int BITS_PER_CELL = 2;
    private static final int PATTERN_COUNT = 1 << (2 * RADIUS * BITS_PER_CELL);
    private static final int[][] LINE_SCORES = new int[OPPONENT + 1][PATTERN_COUNT];

    static {
        for (int side = AI; side <= OPPONENT; side++) {
            for (int pattern = 0; pattern < PATTERN_COUNT; pattern++) {
                LINE_SCORES[side][pattern] = scoreLine(pattern, side);
            }
        }
    }

    final int size;
    final int area;
    private final int[] cells;
    private final int[][] patterns;
    private final int[][] scores;

    GomokuPosition(int size) {
        this.size = size;
        area = size * size;
        cells = new int[area];
        patterns = new int[Utils.DIRECTIONS.length][area];
        scores = new int[OPPONENT + 1][area];
        for (int direction = 0; direction < Utils.DIRECTIONS.length; direction++) {
            int[] step = Utils.DIRECTIONS[direction];
            for (int move = 0; move < area; move++) {
                for (int offset = -RADIUS; offset <= RADIUS; offset++) {
                    int row = move / size + offset * step[0];
                    int col = move % size + offset * step[1];
                    if (!inside(row, col)) {
                        patterns[direction][move] |= WALL << shift(offset);
                    }
                }
            }
        }
    }

    int index(int row, int col) {
        return row * size + col;
    }

    private boolean inside(int row, int col) {
        return row >= 0 && row < size && col >= 0 && col < size;
    }

    boolean empty(int move) {
        return cells[move] == EMPTY;
    }

    int score(int move, int side) {
        return scores[side][move];
    }

    int winningMove(int side) {
        for (int move = 0; move < area; move++) {
            if (empty(move) && score(move, side) >= FIVE) {
                return move;
            }
        }
        return NO_MOVE;
    }

    int distanceToCenter(int move) {
        int row = move / size - size / 2;
        int col = move % size - size / 2;
        return row * row + col * col;
    }

    static int other(int side) {
        return side == AI ? OPPONENT : AI;
    }

    // 每条线存中心点左右各四格，每格两位，中心点按当前评估方落子处理。
    private static int shift(int offset) {
        int slot = offset < 0 ? offset + RADIUS : offset + RADIUS - 1;
        return slot * BITS_PER_CELL;
    }

    void play(int move, int side) {
        cells[move] = side;
        int row = move / size;
        int col = move % size;
        for (int direction = 0; direction < Utils.DIRECTIONS.length; direction++) {
            int[] step = Utils.DIRECTIONS[direction];
            for (int offset = -RADIUS; offset <= RADIUS; offset++) {
                int r = row - offset * step[0];
                int c = col - offset * step[1];
                if (offset == 0 || !inside(r, c)) {
                    continue;
                }
                int target = index(r, c);
                int shift = shift(offset);
                int pattern = patterns[direction][target];
                patterns[direction][target] = (pattern & ~(WALL << shift)) | (side << shift);
                if (empty(target)) {
                    refresh(target);
                }
            }
        }
        if (side == EMPTY) {
            refresh(move);
        }
    }

    void undo(int move) {
        play(move, EMPTY);
    }

    private void refresh(int move) {
        for (int side = AI; side <= OPPONENT; side++) {
            int total = 0;
            int fours = 0;
            int threes = 0;
            for (int[] line : patterns) {
                int score = LINE_SCORES[side][line[move]];
                total += score;
                if (score == FOUR) {
                    fours++;
                } else if (score == THREE) {
                    threes++;
                }
            }
            if (fours >= 2) {
                total += OPEN_FOUR;
            } else if (fours == 1 && threes > 0) {
                total += FOUR_THREE;
            } else if (threes >= 2) {
                total += DOUBLE_THREE;
            }
            scores[side][move] = total;
        }
    }

    private static int scoreLine(int pattern, int side) {
        int stones = 1 << RADIUS;
        int blocked = 0;
        for (int offset = -RADIUS; offset <= RADIUS; offset++) {
            if (offset == 0) {
                continue;
            }
            int cell = (pattern >> shift(offset)) & WALL;
            int bit = 1 << (offset + RADIUS);
            if (cell == side) {
                stones |= bit;
            } else if (cell != EMPTY) {
                blocked |= bit;
            }
        }

        int winningPoints = 0;
        int score = 0;
        for (int start = 0; start <= RADIUS; start++) {
            int window = 0b11111 << start;
            if ((blocked & window) != 0) {
                continue;
            }
            int count = Integer.bitCount(stones & window);
            if (count == 5) {
                return FIVE;
            }
            if (count == 4) {
                winningPoints |= window & ~stones;
            } else if (count >= 2) {
                // 连三和跳三都必须能扩展为两端可成五的四连。
                int ends = 0b100001 << start;
                boolean open = start < RADIUS && ((stones | blocked) & ends) == 0;
                int value = count == 3 ? (open ? THREE : BLOCKED_THREE) : (open ? TWO : BLOCKED_TWO);
                score = Math.max(score, value);
            }
        }
        if (winningPoints != 0) {
            return Integer.bitCount(winningPoints) >= 2 ? OPEN_FOUR : FOUR;
        }
        return score;
    }
}
