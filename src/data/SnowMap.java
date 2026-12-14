package data;

import entities.CircleObstacle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class SnowMap {
    public static final int WIDTH = 960, HEIGHT = 600, CHUNK_SIZE = 512;
    private static final int COLLISION_RADIUS = 3;
    private static final int PRELOAD_RADIUS = COLLISION_RADIUS+1;

    public static final class Prop extends CircleObstacle {
        public final String sprite;
        private Prop(int x, int y, int radius, String sprite) {
            super(x,y,radius);
            this.sprite = sprite;
        }
    }

    private Map<Long,List<Prop>> chunks = new HashMap<>();
    private List<Prop> props = List.of();
    private long seed;
    private int centerX = Integer.MIN_VALUE, centerY = Integer.MIN_VALUE;

    public void reset(long seed, double x, double y) {
        this.seed = seed;
        chunks.clear();
        centerX = centerY = Integer.MIN_VALUE;
        follow(x,y);
    }

    public void follow(double x, double y) {
        int cx = (int)Math.floor(x / CHUNK_SIZE);
        int cy = (int)Math.floor(y / CHUNK_SIZE);
        if (cx == centerX && cy == centerY) return;
        Map<Long,List<Prop>> nearby = new HashMap<>();
        List<Prop> obstacles = new ArrayList<>();
        for (int row = cy - PRELOAD_RADIUS; row <= cy + PRELOAD_RADIUS; row++) {
            for (int col = cx - PRELOAD_RADIUS; col <= cx + PRELOAD_RADIUS; col++) {
                long key = key(col,row);
                List<Prop> chunk = chunks.get(key);
                if (chunk == null) chunk = generate(col,row);
                nearby.put(key,chunk);
                if (Math.abs(col-cx) <= COLLISION_RADIUS && Math.abs(row-cy) <= COLLISION_RADIUS)
                    obstacles.addAll(chunk);
            }
        }
        chunks = nearby;
        props = List.copyOf(obstacles);
        centerX = cx;
        centerY = cy;
    }

    private List<Prop> generate(int col, int row) {
        if (col == 0 && row == 0) {
            return List.of(new Prop(145,164,13,"pine"),new Prop(195,178,12,"ice_rock"),
                    new Prop(310,438,13,"pine"),new Prop(110,468,14,"pine"));
        }
        Random random = new Random(seed ^ (341873128712L * col) ^ (132897987541L * row));
        List<Prop> obstacles = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            int x = col * CHUNK_SIZE + 32 + (i % 3) * 150 + random.nextInt(100);
            int y = row * CHUNK_SIZE + 42 + (i / 3) * 230 + random.nextInt(155);
            if (Math.hypot(x - WIDTH / 2.0,y - HEIGHT / 2.0) < 110) continue;
            boolean tree = random.nextBoolean();
            obstacles.add(new Prop(x,y,tree ? 14 : 12,tree ? "pine" : "ice_rock"));
        }
        return obstacles;
    }

    public List<Prop> props() { return props; }

    public List<Prop> visibleProps(int left,int top,int right,int bottom) {
        List<Prop> visible = new ArrayList<>();
        for (int row = Math.floorDiv(top,CHUNK_SIZE); row <= Math.floorDiv(bottom,CHUNK_SIZE); row++) {
            for (int col = Math.floorDiv(left,CHUNK_SIZE); col <= Math.floorDiv(right,CHUNK_SIZE); col++) {
                List<Prop> chunk = chunks.get(key(col,row));
                visible.addAll(chunk == null ? generate(col,row) : chunk);
            }
        }
        return visible;
    }

    public boolean blocked(double x, double y, double radius) {
        double search = radius + 14;
        int left = (int)Math.floor((x-search) / CHUNK_SIZE);
        int right = (int)Math.floor((x+search) / CHUNK_SIZE);
        int top = (int)Math.floor((y-search) / CHUNK_SIZE);
        int bottom = (int)Math.floor((y+search) / CHUNK_SIZE);
        for (int row = top; row <= bottom; row++) {
            for (int col = left; col <= right; col++) {
                List<Prop> chunk = chunks.get(key(col,row));
                if (chunk == null) continue;
                for (Prop prop : chunk)
                    if (prop.overlapsCircle(x,y,radius)) return true;
            }
        }
        return false;
    }

    private static long key(int col,int row) { return ((long)col << 32) ^ (row & 0xFFFFFFFFL); }
}
