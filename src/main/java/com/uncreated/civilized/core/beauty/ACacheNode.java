package com.uncreated.civilized.core.beauty;

public abstract class ACacheNode {

   private static final int CACHE_LIFETIME = 30 * 20;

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
