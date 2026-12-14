package com.itz0cat.schempilot.pathing;

import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public final class AStarPathfinder {
    private static final int[][] CARDINALS = {
        {1, 0}, {-1, 0}, {0, 1}, {0, -1}
    };
    private static final int[][] DIAGONALS = {
        {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
    };

    private AStarPathfinder() {
    }

    private static final class Node {
        final int x, y, z;
        final double g;
        final double f;
        final Node parent;

        Node(int x, int y, int z, double g, double f, Node parent) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.g = g;
            this.f = f;
            this.parent = parent;
        }
    }

    private static long pack(int x, int y, int z) {
        return BlockPos.asLong(x, y, z);
    }

    public static List<BlockPos> findPath(WorldView world, BlockPos start, Goal goal, int maxFall, int maxIterations) {
        if (world == null || start == null || goal == null) {
            return Collections.emptyList();
        }
        int sx = start.getX();
        int sy = start.getY();
        int sz = start.getZ();

        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(n -> n.f));
        Map<Long, Double> bestG = new HashMap<>();
        Set<Long> closed = new HashSet<>();

        Node startNode = new Node(sx, sy, sz, 0.0, goal.heuristic(sx, sy, sz), null);
        open.add(startNode);
        bestG.put(pack(sx, sy, sz), 0.0);

        Node bestPartial = startNode;
        double bestPartialH = goal.heuristic(sx, sy, sz);

        int iterations = 0;
        while (!open.isEmpty() && iterations < maxIterations) {
            iterations++;
            Node cur = open.poll();
            long curKey = pack(cur.x, cur.y, cur.z);
            if (!closed.add(curKey)) {
                continue;
            }

            if (goal.isInGoal(cur.x, cur.y, cur.z)) {
                return reconstruct(cur);
            }

            double h = goal.heuristic(cur.x, cur.y, cur.z);
            if (h < bestPartialH) {
                bestPartialH = h;
                bestPartial = cur;
            }

            // 1. Cardinal moves: flat, step-up, step-down/fall, parkour 1-gap
            for (int[] d : CARDINALS) {
                int nx = cur.x + d[0];
                int nz = cur.z + d[1];

                // Flat walk
                if (world.canStandAt(nx, cur.y, nz)) {
                    offer(open, bestG, closed, cur, nx, cur.y, nz, 1.0, goal);
                }

                // Step-up (+1Y): need headroom at cur.y+2
                if (world.isPassable(cur.x, cur.y + 2, cur.z) && world.canStandAt(nx, cur.y + 1, nz)) {
                    offer(open, bestG, closed, cur, nx, cur.y + 1, nz, 1.8, goal);
                }

                // Fall down (1..maxFall)
                if (world.isPassable(nx, cur.y, nz) && world.isPassable(nx, cur.y + 1, nz)) {
                    for (int drop = 1; drop <= maxFall; drop++) {
                        int ny = cur.y - drop;
                        if (world.canStandAt(nx, ny, nz)) {
                            offer(open, bestG, closed, cur, nx, ny, nz, 1.0 + drop * 0.4, goal);
                            break;
                        }
                        if (!world.isPassable(nx, ny, nz) || world.isDangerous(nx, ny, nz)) {
                            break;
                        }
                    }
                }

                // 1-block gap parkour jump
                int jx = cur.x + d[0] * 2;
                int jz = cur.z + d[1] * 2;
                if (world.isPassable(nx, cur.y, nz)
                    && world.isPassable(nx, cur.y + 1, nz)
                    && world.isPassable(nx, cur.y + 2, nz)
                    && world.isPassable(cur.x, cur.y + 2, cur.z)
                    && world.canStandAt(jx, cur.y, jz)) {
                    offer(open, bestG, closed, cur, jx, cur.y, jz, 2.6, goal);
                }
            }

            // 2. Diagonal flat moves (avoid corner clipping)
            for (int[] d : DIAGONALS) {
                int nx = cur.x + d[0];
                int nz = cur.z + d[1];
                if (world.canStandAt(nx, cur.y, nz)
                    && world.isPassable(cur.x + d[0], cur.y, cur.z)
                    && world.isPassable(cur.x + d[0], cur.y + 1, cur.z)
                    && world.isPassable(cur.x, cur.y, cur.z + d[1])
                    && world.isPassable(cur.x, cur.y + 1, cur.z + d[1])) {
                    offer(open, bestG, closed, cur, nx, cur.y, nz, 1.414, goal);
                }
            }

            // 3. Climbable / swim up & down
            if (world.isClimbable(cur.x, cur.y, cur.z) || world.isLiquid(cur.x, cur.y, cur.z)) {
                if (world.isPassable(cur.x, cur.y + 1, cur.z) && world.isPassable(cur.x, cur.y + 2, cur.z)) {
                    offer(open, bestG, closed, cur, cur.x, cur.y + 1, cur.z, 1.5, goal);
                }
                if (world.canStandAt(cur.x, cur.y - 1, cur.z)) {
                    offer(open, bestG, closed, cur, cur.x, cur.y - 1, cur.z, 1.5, goal);
                }
            }
        }

        // If exact goal wasn't reached within budget, return best partial if it made progress
        if (bestPartial != startNode) {
            return reconstruct(bestPartial);
        }
        return Collections.emptyList();
    }

    private static void offer(
        PriorityQueue<Node> open,
        Map<Long, Double> bestG,
        Set<Long> closed,
        Node parent,
        int nx, int ny, int nz,
        double stepCost,
        Goal goal
    ) {
        long key = pack(nx, ny, nz);
        if (closed.contains(key)) {
            return;
        }
        double ng = parent.g + stepCost;
        Double prev = bestG.get(key);
        if (prev == null || ng < prev) {
            bestG.put(key, ng);
            open.add(new Node(nx, ny, nz, ng, ng + goal.heuristic(nx, ny, nz) * 1.05, parent));
        }
    }

    private static List<BlockPos> reconstruct(Node end) {
        List<BlockPos> path = new ArrayList<>();
        Node cur = end;
        while (cur != null) {
            path.add(new BlockPos(cur.x, cur.y, cur.z));
            cur = cur.parent;
        }
        Collections.reverse(path);
        return path;
    }
}
