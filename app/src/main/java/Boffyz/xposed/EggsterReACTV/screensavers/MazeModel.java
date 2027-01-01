package Boffyz.xposed.EggsterReACTV.screensavers;

import java.util.Random;

/**
 * The 3D Maze: a random maze, an autopilot that walks through it, and the ray-casting math for
 * looking at it in first person. Plain Java (no Android classes) so it can be tested on its own.
 *
 * The maze is a grid of blocks: every maze cell and every wall is one block. Cells sit on odd
 * block numbers, the blocks between two cells are either wall or an opening.
 */
final class MazeModel {

    static final byte OPEN = 0;
    static final byte WALL = 1;

    /** Length of the camera plane: how wide the view is (0.66 is about a 66 degree view). */
    static final double FOV = 0.66;

    // directions: 0 = east (+x), 1 = south (+y), 2 = west, 3 = north
    private static final int[] DX = {1, 0, -1, 0};
    private static final int[] DY = {0, 1, 0, -1};

    /** What a ray hit. Reused between calls so nothing is allocated while drawing. */
    static final class Hit {
        double dist;   // distance along the view direction (not the straight-line distance)
        int side;      // 0 = hit a wall facing east/west, 1 = facing north/south
        double wallX;  // where along the wall it hit, 0..1
        int cellX;     // block that was hit
        int cellY;
    }

    final int cols;
    final int rows;
    final int mapW;
    final int mapH;
    final byte[][] map; // [y][x]

    // the camera, in blocks
    double px;
    double py;
    double heading; // radians: 0 = east, pi/2 = south

    private int cellX;          // block of the cell the camera is in (or just left)
    private int cellY;
    private int dir;            // direction of travel
    private int targetCx;       // block of the cell it is walking to
    private int targetCy;
    private boolean turning;
    private double targetHeading;

    // the pictures standing in the corridors
    int itemCount = 0;
    double[] itemX = new double[0];
    double[] itemY = new double[0];
    int[] itemSeed = new int[0];

    private final Random random;

    MazeModel(int cols, int rows, Random random) {
        this.cols = Math.max(3, cols);
        this.rows = Math.max(3, rows);
        this.mapW = 2 * this.cols + 1;
        this.mapH = 2 * this.rows + 1;
        this.map = new byte[mapH][mapW];
        this.random = random;
        generate();
        startWalker();
    }

    // ---------------------------------------------------------------- building the maze

    private void generate() {
        for (int y = 0; y < mapH; y++) {
            for (int x = 0; x < mapW; x++) {
                map[y][x] = WALL;
            }
        }
        // depth-first "recursive backtracker": carves a maze where every cell can be reached
        final boolean[][] visited = new boolean[rows][cols];
        final int[] stackX = new int[cols * rows];
        final int[] stackY = new int[cols * rows];
        int sp = 0;
        stackX[0] = random.nextInt(cols);
        stackY[0] = random.nextInt(rows);
        sp = 1;
        visited[stackY[0]][stackX[0]] = true;
        map[2 * stackY[0] + 1][2 * stackX[0] + 1] = OPEN;
        final int[] options = new int[4];
        while (sp > 0) {
            final int cx = stackX[sp - 1];
            final int cy = stackY[sp - 1];
            int n = 0;
            for (int d = 0; d < 4; d++) {
                final int nx = cx + DX[d];
                final int ny = cy + DY[d];
                if (nx >= 0 && ny >= 0 && nx < cols && ny < rows && !visited[ny][nx]) {
                    options[n++] = d;
                }
            }
            if (n == 0) {
                sp--;
                continue;
            }
            final int d = options[random.nextInt(n)];
            final int nx = cx + DX[d];
            final int ny = cy + DY[d];
            map[2 * cy + 1 + DY[d]][2 * cx + 1 + DX[d]] = OPEN; // the wall between the two cells
            map[2 * ny + 1][2 * nx + 1] = OPEN;
            visited[ny][nx] = true;
            stackX[sp] = nx;
            stackY[sp] = ny;
            sp++;
        }
        // knock out a few extra walls so there are loops and the walk isn't all dead ends
        final int extra = (cols * rows) / 8;
        for (int k = 0; k < extra; k++) {
            final int cx = random.nextInt(cols);
            final int cy = random.nextInt(rows);
            final int d = random.nextInt(4);
            final int nx = cx + DX[d];
            final int ny = cy + DY[d];
            if (nx >= 0 && ny >= 0 && nx < cols && ny < rows) {
                map[2 * cy + 1 + DY[d]][2 * cx + 1 + DX[d]] = OPEN;
            }
        }
    }

    /** Puts up to count pictures in random corridors, never in the cell the walk starts in. */
    void placeItems(int count) {
        final int cells = cols * rows;
        final int n = Math.max(0, Math.min(count, cells - 1));
        final int[] order = new int[cells];
        for (int i = 0; i < cells; i++) {
            order[i] = i;
        }
        for (int i = cells - 1; i > 0; i--) { // shuffle
            final int j = random.nextInt(i + 1);
            final int t = order[i];
            order[i] = order[j];
            order[j] = t;
        }
        itemX = new double[n];
        itemY = new double[n];
        itemSeed = new int[n];
        itemCount = 0;
        final int startCx = (startCellX - 1) / 2;
        final int startCy = (startCellY - 1) / 2;
        for (int i = 0; i < cells && itemCount < n; i++) {
            final int cx = order[i] % cols;
            final int cy = order[i] / cols;
            if (cx == startCx && cy == startCy) {
                continue;
            }
            // off to one side of the corridor, so the walk passes beside it
            itemX[itemCount] = 2 * cx + 1 + 0.5 + (random.nextDouble() - 0.5) * 0.5;
            itemY[itemCount] = 2 * cy + 1 + 0.5 + (random.nextDouble() - 0.5) * 0.5;
            itemSeed[itemCount] = random.nextInt(Integer.MAX_VALUE);
            itemCount++;
        }
    }

    // ---------------------------------------------------------------- the autopilot

    private int startCellX;
    private int startCellY;

    private void startWalker() {
        cellX = 2 * random.nextInt(cols) + 1;
        cellY = 2 * random.nextInt(rows) + 1;
        startCellX = cellX;
        startCellY = cellY;
        px = cellX + 0.5;
        py = cellY + 0.5;
        // face any open way out
        int first = 0;
        for (int d = 0; d < 4; d++) {
            if (map[cellY + DY[d]][cellX + DX[d]] == OPEN) {
                first = d;
                break;
            }
        }
        dir = first;
        heading = dir * Math.PI / 2;
        targetHeading = heading;
        turning = false;
        targetCx = cellX + 2 * DX[dir];
        targetCy = cellY + 2 * DY[dir];
    }

    /**
     * Walks the camera along the corridors: straight ahead, and at each cell it either carries on or
     * turns on the spot, like the old screensaver.
     *
     * @param walkSpeed blocks per second
     * @param turnSpeed radians per second
     */
    void step(double dt, double walkSpeed, double turnSpeed) {
        if (turning) {
            final double delta = angleDiff(targetHeading, heading);
            final double maxTurn = turnSpeed * dt;
            if (Math.abs(delta) <= maxTurn) {
                heading = targetHeading;
                turning = false;
            } else {
                heading += Math.signum(delta) * maxTurn;
            }
            return;
        }
        final double tx = targetCx + 0.5;
        final double ty = targetCy + 0.5;
        final double ddx = tx - px;
        final double ddy = ty - py;
        final double dist = Math.hypot(ddx, ddy);
        final double move = walkSpeed * dt;
        if (move >= dist) {
            px = tx;
            py = ty;
            cellX = targetCx;
            cellY = targetCy;
            chooseNext();
        } else {
            px += ddx / dist * move;
            py += ddy / dist * move;
        }
    }

    private void chooseNext() {
        final int back = (dir + 2) % 4;
        final int[] open = new int[4];
        int n = 0;
        boolean straightOpen = false;
        for (int d = 0; d < 4; d++) {
            if (map[cellY + DY[d]][cellX + DX[d]] == OPEN) {
                open[n++] = d;
                if (d == dir) {
                    straightOpen = true;
                }
            }
        }
        int chosen;
        if (n == 1) {
            chosen = open[0]; // a dead end: the only way is back
        } else {
            final int[] candidates = new int[4];
            int m = 0;
            for (int i = 0; i < n; i++) {
                if (open[i] != back) {
                    candidates[m++] = open[i];
                }
            }
            if (straightOpen && random.nextFloat() < 0.6f) {
                chosen = dir; // keep going straight most of the time
            } else {
                chosen = candidates[random.nextInt(m)];
            }
        }
        dir = chosen;
        targetCx = cellX + 2 * DX[dir];
        targetCy = cellY + 2 * DY[dir];
        final double newHeading = dir * Math.PI / 2;
        if (Math.abs(angleDiff(newHeading, heading)) > 1e-6) {
            turning = true;
            targetHeading = newHeading;
        }
    }

    /** a - b, wrapped to (-pi, pi]. */
    static double angleDiff(double a, double b) {
        double d = a - b;
        while (d > Math.PI) {
            d -= 2 * Math.PI;
        }
        while (d <= -Math.PI) {
            d += 2 * Math.PI;
        }
        return d;
    }

    // ---------------------------------------------------------------- looking around

    double dirX() {
        return Math.cos(heading);
    }

    double dirY() {
        return Math.sin(heading);
    }

    /** The view direction plus camera-plane ray for a screen column; cameraX runs from -1 (left) to 1 (right). */
    void rayFor(double cameraX, double[] out) {
        final double dx = Math.cos(heading);
        final double dy = Math.sin(heading);
        out[0] = dx + (-dy * FOV) * cameraX;
        out[1] = dy + (dx * FOV) * cameraX;
    }

    /** Finds the first wall along the ray (a digital differential analyzer: steps from block to block). */
    void castRay(double rayDx, double rayDy, Hit hit) {
        int mapX = (int) Math.floor(px);
        int mapY = (int) Math.floor(py);
        final double deltaX = rayDx == 0 ? 1e30 : Math.abs(1.0 / rayDx);
        final double deltaY = rayDy == 0 ? 1e30 : Math.abs(1.0 / rayDy);
        final int stepX;
        final int stepY;
        double sideX;
        double sideY;
        if (rayDx < 0) {
            stepX = -1;
            sideX = (px - mapX) * deltaX;
        } else {
            stepX = 1;
            sideX = (mapX + 1.0 - px) * deltaX;
        }
        if (rayDy < 0) {
            stepY = -1;
            sideY = (py - mapY) * deltaY;
        } else {
            stepY = 1;
            sideY = (mapY + 1.0 - py) * deltaY;
        }
        int side = 0;
        for (int guard = 0; guard < mapW + mapH + 4; guard++) {
            if (sideX < sideY) {
                sideX += deltaX;
                mapX += stepX;
                side = 0;
            } else {
                sideY += deltaY;
                mapY += stepY;
                side = 1;
            }
            if (mapX < 0 || mapY < 0 || mapX >= mapW || mapY >= mapH || map[mapY][mapX] == WALL) {
                break;
            }
        }
        double dist = side == 0 ? sideX - deltaX : sideY - deltaY;
        if (dist < 1e-4) {
            dist = 1e-4;
        }
        double wallX = side == 0 ? py + dist * rayDy : px + dist * rayDx;
        wallX -= Math.floor(wallX);
        hit.dist = dist;
        hit.side = side;
        hit.wallX = wallX;
        hit.cellX = mapX;
        hit.cellY = mapY;
    }

    /**
     * Works out where a point in the maze shows up on screen.
     *
     * @param out out[0] = how far across the screen (0 = left edge, 1 = right edge), out[1] = depth
     * @return false if the point is behind (or almost level with) the camera
     */
    boolean project(double wx, double wy, double[] out) {
        final double dx = wx - px;
        final double dy = wy - py;
        final double dirX = Math.cos(heading);
        final double dirY = Math.sin(heading);
        final double planeX = -dirY * FOV;
        final double planeY = dirX * FOV;
        final double invDet = 1.0 / (planeX * dirY - dirX * planeY);
        final double tx = invDet * (dirY * dx - dirX * dy);
        final double ty = invDet * (-planeY * dx + planeX * dy);
        if (ty <= 0.05) {
            return false;
        }
        out[0] = 0.5 * (1.0 + tx / ty);
        out[1] = ty;
        return true;
    }
}
