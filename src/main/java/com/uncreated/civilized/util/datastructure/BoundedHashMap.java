package com.uncreated.civilized.util.datastructure;

import java.util.LinkedHashMap;
import java.util.Map;

public class BoundedHashMap<K, V> extends LinkedHashMap<K, V> {
   private final int maxSize;

   public BoundedHashMap(int maxSize) {
      // accessOrder = true -> Least Recently Used (LRU) eviction
      super(maxSize, 0.75f, true);
      this.maxSize = maxSize;
   }

   @Override
   protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
      return size() > maxSize;
   }
}
