package cn.craftnext.gomoku.ai;

import cn.craftnext.gomoku.entity.GomokuBasePieceEntity;
import cn.craftnext.gomoku.entity.GomokuChessboardEntity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

import static cn.craftnext.gomoku.ai.GomokuPosition.*;

/**
 * 带必应手延伸的 Alpha-Beta 搜索。
 */
public class HardAI extends MediumAI {

    private static final int SEARCH_DEPTH = 8;
    private static final int NODE_LIMIT = 32_000;
    private static final int TABLE_SIZE = 1 << 14;
    private static final int ROOT_CANDIDATES = 14;
    private static final int CANDIDATES = 8;
    private static final int MAX_PLY = 18;
    private static final int SHORT_FORCING_MOVES = 3;
    private static final int MAX_FORCING_MOVES = 10;
    private static final int FORCING_NODE_LIMIT = 1_500;
    private static final int WIN = 100_000_000;

    public HardAI(GomokuChessboardEntity chessboardEntity) {
        super(chessboardEntity);
    }

    @Override
    int chooseMove(GomokuPosition position) {
        return new Search(position).bestMove();
    }

    public List<int[]> getMoveHistory(GomokuBasePieceEntity[][] board) {
        List<int[]> moves = new ArrayList<>();
        for (int row = 0; row < board.length; row++) {
            for (int col = 0; col < board[row].length; col++) {
                if (board[row][col] != null) {
                    moves.add(new int[]{row, col});
                }
            }
        }
        return moves;
    }

    static final class Search {
        private final GomokuPosition position;
        private final int[][] moves = new int[MAX_PLY + 1][ROOT_CANDIDATES];
        private final int[][] priorities = new int[MAX_PLY + 1][ROOT_CANDIDATES];
        private final boolean[] losingMoves;
        private final long[][] keys;
        private final Entry[] table = new Entry[TABLE_SIZE];
        private final Set<Long> forcingPositions = new HashSet<>();
        private long hash;
        private int rootMove = NO_MOVE;
        private int preferredMove = NO_MOVE;
        private int nodes;
        private int forcingNodes;

        Search(GomokuPosition position) {
            this.position = position;
            this.losingMoves = new boolean[position.area];
            this.keys = new long[OPPONENT + 1][position.area];
            SplittableRandom random = new SplittableRandom(0);
            for (int side = AI; side <= OPPONENT; side++) {
                for (int move = 0; move < position.area; move++) {
                    keys[side][move] = random.nextLong();
                }
            }
        }

        int bestMove() {
            int win = position.winningMove(AI);
            if (win != NO_MOVE) {
                return win;
            }
            int block = position.winningMove(OPPONENT);
            if (block != NO_MOVE) {
                return block;
            }
            int forcedWin = findForcingWin(AI);
            if (forcedWin != NO_MOVE) {
                return forcedWin;
            }

            preferredMove = findForcingWin(OPPONENT);
            // 每轮优先搜上次的最佳落点，达到节点上限时只取完整轮次的结果。
            for (int depth = 2; depth <= SEARCH_DEPTH; depth += 2) {
                int score = negamax(AI, depth, 0, -WIN, WIN);
                if (nodes > NODE_LIMIT) {
                    break;
                }
                if (rootMove != NO_MOVE && losingMoves[rootMove]) {
                    return findAlternativeDefense();
                }
                preferredMove = rootMove;
                if (score >= WIN - MAX_PLY || rootMove == NO_MOVE) {
                    break;
                }
            }
            return preferredMove;
        }

        // 首批候选全部允许对手连续冲四时，低分甚至零分的空点也可能是唯一防守点。
        private int findAlternativeDefense() {
            int unverified = NO_MOVE;
            for (int move = 0; move < position.area; move++) {
                if (!position.empty(move) || losingMoves[move]) {
                    continue;
                }
                position.play(move, AI);
                int forcedWin = findForcingWin(OPPONENT);
                position.undo(move);
                if (forcedWin != NO_MOVE) {
                    continue;
                }
                if (!forcingSearchTruncated()) {
                    return move;
                }
                if (unverified == NO_MOVE) {
                    unverified = move;
                }
            }
            return unverified != NO_MOVE ? unverified : rootMove;
        }

        private int findForcingWin(int side) {
            // 两轮共用节点预算，先查短杀，避免某条长分支耗尽全部额度。
            forcingNodes = 0;
            forcingPositions.clear();
            int win = forcingWin(side, SHORT_FORCING_MOVES, 0L);
            if (win != NO_MOVE || forcingNodes < SHORT_FORCING_MOVES || forcingSearchTruncated()) {
                return win;
            }
            forcingPositions.clear();
            return forcingWin(side, MAX_FORCING_MOVES, 0L);
        }

        private boolean forcingSearchTruncated() {
            return forcingNodes > FORCING_NODE_LIMIT;
        }

        // 只沿冲四和唯一挡点追算。挡子也可能反冲四，下一轮必须先解掉它。
        private int forcingWin(int side, int remaining, long forcingHash) {
            // 同一组冲四和挡子可以按不同次序落下，得到相同局面时剩余深度也相同。
            if (!forcingPositions.add(forcingHash) || ++forcingNodes > FORCING_NODE_LIMIT) {
                return NO_MOVE;
            }
            int opponent = other(side);
            int block = NO_MOVE;
            int threats = 0;
            int fork = NO_MOVE;
            for (int move = 0; move < position.area; move++) {
                if (!position.empty(move)) {
                    continue;
                }
                if (position.score(move, side) >= FIVE) {
                    return move;
                }
                if (position.score(move, opponent) >= FIVE) {
                    block = move;
                    threats++;
                }
                if (position.score(move, side) >= OPEN_FOUR) {
                    fork = move;
                }
            }
            if (threats > 1) {
                return NO_MOVE;
            }
            if (block == NO_MOVE && fork != NO_MOVE) {
                return fork;
            }
            if (block != NO_MOVE && position.score(block, side) >= OPEN_FOUR) {
                return block;
            }
            if (remaining == 1) {
                return NO_MOVE;
            }
            for (int move = 0; move < position.area; move++) {
                if (!position.empty(move) || (block != NO_MOVE && move != block)
                        || position.score(move, side) < FOUR) {
                    continue;
                }
                position.play(move, side);
                int reply = position.winningMove(side);
                position.play(reply, opponent);
                long nextHash = forcingHash ^ keys[side][move] ^ keys[opponent][reply];
                int continuation = forcingWin(side, remaining - 1, nextHash);
                position.undo(reply);
                position.undo(move);
                if (continuation != NO_MOVE) {
                    return move;
                }
                if (forcingSearchTruncated()) {
                    break;
                }
            }
            return NO_MOVE;
        }

        private int negamax(int side, int depth, int ply, int alpha, int beta) {
            if (++nodes > NODE_LIMIT) {
                return 0;
            }
            // 每次决策独享置换表，哈希只需记录相对于初始棋盘的落子。
            int slot = (int) hash & (TABLE_SIZE - 1);
            Entry cached = table[slot];
            int preferred = NO_MOVE;
            if (cached != null && cached.hash == hash) {
                preferred = cached.move;
                if (cached.depth == depth && (cached.bound == Bound.EXACT
                        || (cached.bound == Bound.LOWER && cached.score >= beta)
                        || (cached.bound == Bound.UPPER && cached.score <= alpha))) {
                    return cached.score;
                }
            }
            if (ply == 0) {
                preferred = preferredMove;
            }
            int opponent = other(side);
            int block = NO_MOVE;
            int threats = 0;
            int fork = NO_MOVE;
            int count = 0;
            int attackSum = 0;
            int defenseSum = 0;
            int bestAttack = 0;
            boolean leaf = depth <= 0 || ply == MAX_PLY;
            for (int move = 0; move < position.area; move++) {
                if (!position.empty(move)) {
                    continue;
                }
                int attack = position.score(move, side);
                int defense = position.score(move, opponent);
                if (attack >= FIVE) {
                    if (ply == 0) {
                        rootMove = move;
                    }
                    return WIN - ply;
                }
                if (defense >= FIVE) {
                    block = move;
                    threats++;
                }
                if (attack >= OPEN_FOUR) {
                    fork = move;
                }
                if (leaf) {
                    attackSum += attack;
                    defenseSum += defense;
                    bestAttack = Math.max(bestAttack, attack);
                } else if (attack + defense > 0) {
                    int priority = 2 * attack + defense;
                    if (move == preferred) {
                        priority += OPEN_FOUR;
                    }
                    count = insert(ply, count, move, priority);
                }
            }

            if (threats > 1) {
                return -WIN + ply + 1;
            }
            if (block == NO_MOVE && fork != NO_MOVE) {
                return WIN - ply - 2;
            }
            if (ply == MAX_PLY || (leaf && block == NO_MOVE)) {
                return attackSum - defenseSum + bestAttack;
            }
            if (block != NO_MOVE) {
                moves[ply][0] = block;
                count = 1;
            } else if (count == 0) {
                if (ply == 0) {
                    rootMove = MediumAI.bestMove(position);
                }
                return 0;
            }
            int nextDepth = block == NO_MOVE ? depth - 1 : depth;
            int originalAlpha = alpha;
            int best = -WIN;
            int bestMove = NO_MOVE;
            for (int i = 0; i < count; i++) {
                int move = moves[ply][i];
                position.play(move, side);
                hash ^= keys[side][move];
                if (ply == 0 && depth == 2 && preferredMove != NO_MOVE) {
                    losingMoves[move] = findForcingWin(opponent) != NO_MOVE;
                }
                int score = ply == 0 && losingMoves[move] ? -WIN + 1
                        : -negamax(opponent, nextDepth, ply + 1, -beta, -alpha);
                hash ^= keys[side][move];
                position.undo(move);
                if (nodes > NODE_LIMIT) {
                    return 0;
                }
                if (score > best) {
                    best = score;
                    bestMove = move;
                }
                alpha = Math.max(alpha, best);
                if (alpha >= beta) {
                    break;
                }
            }
            if (ply == 0) {
                rootMove = bestMove;
            }
            Bound bound = best <= originalAlpha ? Bound.UPPER : best >= beta ? Bound.LOWER : Bound.EXACT;
            table[slot] = new Entry(hash, depth, bestMove, best, bound);
            return best;
        }

        private enum Bound { EXACT, LOWER, UPPER }

        private record Entry(long hash, int depth, int move, int score, Bound bound) {}

        private int insert(int ply, int count, int move, int priority) {
            int limit = ply == 0 ? ROOT_CANDIDATES : CANDIDATES;
            int rank = priority * position.area - position.distanceToCenter(move);
            int index = count;
            while (index > 0 && rank > priorities[ply][index - 1]) {
                if (index < limit) {
                    priorities[ply][index] = priorities[ply][index - 1];
                    moves[ply][index] = moves[ply][index - 1];
                }
                index--;
            }
            if (index < limit) {
                moves[ply][index] = move;
                priorities[ply][index] = rank;
            }
            return Math.min(limit, count + 1);
        }
    }
}
