package com.uncreated.civilized.util.random;

import java.util.PriorityQueue;
import java.util.SplittableRandom;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.server.level.ServerLevel;

/**
 * Triggers an event a number of times each day, at random times. The times only depend on the seed and the day, so that
 * reloading the settlement halfway through the day doesn't trigger events again.
 */
public class DailyEventScheduler {

   private final long seed;

   private final int eventsRollsPerDay;
   private final int eventWindowStartTime;
   private final int eventWindowCutoffTime;

   private final PriorityQueue<Long> eventQueue;
   private boolean needNewEvents;

   private final Logger LOGGER = LogUtils.getLogger();

   public DailyEventScheduler(
         long seed,
         int eventsRollsPerDay,
         int eventWindowStartTime,
         int eventWindowCutoffTime) {
      this.seed = seed;
      this.eventsRollsPerDay = eventsRollsPerDay;
      this.eventWindowStartTime = eventWindowStartTime;
      this.eventWindowCutoffTime = eventWindowCutoffTime;
      // the capacity must be at least 1, even when there are no events to roll
      this.eventQueue = new PriorityQueue<>(Math.max(1, this.eventsRollsPerDay));
      this.needNewEvents = true;
   }

   public void tick(ServerLevel level, long gameTime, Runnable onEventTriggered) {

      long todayTime = level.getOverworldClockTime() % 24000;
      if (todayTime >= eventWindowStartTime && todayTime < eventWindowCutoffTime) {
         if (needNewEvents) {
            eventQueue.clear();
            long today = level.getOverworldClockTime() / 24000;
            SplittableRandom random = new SplittableRandom(seed + today);
            for (int i = 0; i < eventsRollsPerDay; i++) {
               long eventTime = random.nextLong(eventWindowStartTime, eventWindowCutoffTime);
               if (eventTime >= todayTime) // otherwise it already happened before the settlement was loaded
                  eventQueue.add(eventTime);
            }

            LOGGER.debug(
                  "Queued {} new events at the respective times: {}",
                  eventQueue.size(),
                  String.join(", ", eventQueue.stream().map(String::valueOf).toList()));

            needNewEvents = false;
         }
         if (!eventQueue.isEmpty() && todayTime >= eventQueue.peek()) {
            Long eventDayTime = eventQueue.remove();

            LOGGER.debug("Event (which was scheduled for {}) was triggered at {}", eventDayTime, todayTime);
            // event has been triggered
            onEventTriggered.run();
         }
      } else if (!needNewEvents) {
         // event window closes at the end of the day
         // mark that we need to queue new events when the day is done
         needNewEvents = true;
         eventQueue.clear();
         LOGGER.debug("Event window has closed for today.");
      }
   }

}
