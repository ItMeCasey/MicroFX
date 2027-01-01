package com.itmecasey.microfx.core.effect;

/** What the cave dust asks about a block. */
public interface CaveView {
    /** Open air the sky never reaches. */
    boolean isCaveAir(int blockX, int blockY, int blockZ);
}
