package com.itmecasey.microfx.core.pool;

import java.util.Arrays;

/**
 * Every live micro-particle, in arrays sized once. Each priority is a linked list, oldest first, so that eviction and
 * expiry are constant time. Nothing here allocates after construction.
 */
public final class ParticlePool {
    public static final int NONE = -1;
    private static final Priority[] PRIORITIES = Priority.values();

    public final double[] x, y, z;
    public final float[] vx, vy, vz;
    public final int[] argb;
    public final float[] age;
    public final int[] life;
    public final float[] speed;
    public final byte[] kind;
    public final float[] size;
    private final int[] live = new int[8];

    private final int[] next, prev, free;
    private final byte[] priority;
    private final int[] head = new int[PRIORITIES.length];
    private final int[] tail = new int[PRIORITIES.length];
    private int freeCount;
    private int limit;

    public ParticlePool(int capacity) {
        x = new double[capacity];
        y = new double[capacity];
        z = new double[capacity];
        vx = new float[capacity];
        vy = new float[capacity];
        vz = new float[capacity];
        argb = new int[capacity];
        age = new float[capacity];
        speed = new float[capacity];
        life = new int[capacity];
        kind = new byte[capacity];
        size = new float[capacity];
        next = new int[capacity];
        prev = new int[capacity];
        free = new int[capacity];
        priority = new byte[capacity];
        limit = capacity;
        clear();
    }

    public int capacity() {
        return next.length;
    }

    public int size() {
        return next.length - freeCount;
    }

    /** Live particles of one kind. */
    public int live(byte particleKind) {
        return live[particleKind];
    }

    /** Sets how many particles may live at once, evicting the extra ones. */
    public void limit(int newLimit) {
        limit = Math.max(0, Math.min(newLimit, next.length));
        while (size() > limit) {
            release(head[lowest()]);
        }
    }

    public void clear() {
        for (int i = 0; i < free.length; i++) {
            free[i] = free.length - 1 - i;
        }
        freeCount = free.length;
        Arrays.fill(live, 0);
        for (int p = 0; p < head.length; p++) {
            head[p] = NONE;
            tail[p] = NONE;
        }
    }

    /**
     * Takes a slot for a new particle. When the pool is full the oldest particle of the lowest priority makes room,
     * unless every live one outranks the new one.
     *
     * @return false if the particle was dropped
     */
    public boolean add(Priority rank, byte particleKind, double px, double py, double pz,
                       float dx, float dy, float dz, int color, int lifeTicks) {
        if (limit == 0) {
            return false;
        }
        if (size() >= limit) {
            int low = lowest();
            if (low > rank.ordinal()) {
                return false;
            }
            release(head[low]);
        }
        int slot = free[--freeCount];
        x[slot] = px;
        y[slot] = py;
        z[slot] = pz;
        vx[slot] = dx;
        vy[slot] = dy;
        vz[slot] = dz;
        argb[slot] = color;
        age[slot] = 0;
        life[slot] = lifeTicks;
        kind[slot] = particleKind;
        size[slot] = 1;
        speed[slot] = 1;
        live[particleKind]++;
        int p = rank.ordinal();
        priority[slot] = (byte) p;
        prev[slot] = tail[p];
        next[slot] = NONE;
        if (tail[p] == NONE) {
            head[p] = slot;
        } else {
            next[tail[p]] = slot;
        }
        tail[p] = slot;
        return true;
    }

    /** Sets the size and speed of the particle just added at this priority. */
    public void styleNewest(Priority rank, float pixels, float rate) {
        int slot = tail[rank.ordinal()];
        size[slot] = pixels;
        speed[slot] = rate;
    }

    /** Ages and moves everything by one tick and frees what has expired. */
    public void tick() {
        for (int p = 0; p < head.length; p++) {
            int slot = head[p];
            while (slot != NONE) {
                int following = next[slot];
                if ((age[slot] += speed[slot]) >= life[slot]) {
                    release(slot);
                } else {
                    move(slot);
                }
                slot = following;
            }
        }
    }

    private void move(int slot) {
        if (kind[slot] == Kind.FOAM) {
            return;
        }
        // A slower particle takes a smaller step of the same path.
        float step = speed[slot];
        x[slot] += vx[slot] * step;
        y[slot] += vy[slot] * step;
        z[slot] += vz[slot] * step;
        if (kind[slot] == Kind.SPARK) {
            float drag = 1 - 0.08f * step;
            vy[slot] -= 0.008f * step;
            vx[slot] *= drag;
            vz[slot] *= drag;
        } else if (kind[slot] != Kind.MOTE) {
            float drag = 1 - (kind[slot] == Kind.MIST ? 0.08f : 0.2f) * step;
            vx[slot] *= drag;
            vy[slot] *= drag;
            vz[slot] *= drag;
        }
    }

    /** First live slot of a priority, or {@link #NONE}. */
    public int first(Priority rank) {
        return head[rank.ordinal()];
    }

    /** The slot after this one in the same priority, or {@link #NONE}. */
    public int next(int slot) {
        return next[slot];
    }

    private int lowest() {
        int p = 0;
        while (head[p] == NONE) {
            p++;
        }
        return p;
    }

    private void release(int slot) {
        int p = priority[slot];
        live[kind[slot]]--;
        if (prev[slot] == NONE) {
            head[p] = next[slot];
        } else {
            next[prev[slot]] = next[slot];
        }
        if (next[slot] == NONE) {
            tail[p] = prev[slot];
        } else {
            prev[next[slot]] = prev[slot];
        }
        free[freeCount++] = slot;
    }
}
