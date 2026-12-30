package com.uncreated.civilized.core.beauty;

import static com.uncreated.civilized.core.beauty.BeautyCluster.CACHE_LIFETIME;

public abstract class ACacheNode {

    private long lastUpdatedTime;

    public ACacheNode(long currentGameTime) {
        commitUpdate(currentGameTime);
    }

    public final void commitUpdate(long currentGameTime) {
        this.lastUpdatedTime = currentGameTime;
    }

    public final boolean isStale(long currentGameTime) {
        return currentGameTime - lastUpdatedTime >= CACHE_LIFETIME;
    }

}
