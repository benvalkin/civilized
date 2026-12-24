### High priority

### Medium Priority

2. Toasts: The achievement-like toasts are a little bulky to look at, especially for less important notifications - e.g.
   returning visitors, visitors ready to join, etc. We may need a lighter-weight toast of some kind, I was thinking
   maybe a top-left white text message + audio cue (we could have different audio cues for different things), kind of
   like Rimworld
4. Standardize movement speed
   * we need to standardize (i.e. introduce constants for) movement speeds.
     * stroll
     * walk
     * jog
     * sprint
7. Merchant visitors become scheduled settlement events instead of random visitors
   * I think this means we should also add a SettlementEventScheduler class that behaves like rimworld. It's able to
     schedule events every few days at a carefully controlled interval. Event scheduling will be important for raids
     later on.
8. Children should play tag
   * A child invites others to play tag. The instigating child (the chaser) then tries to follow the nearest invited
     child (runner), who then tries to flee up to 10 blocks away from the chaser at a 90% the chaser's movement speed
     (so that the chaser eventually catches up). If the chaser gets within 1.5 blocks of any runner, the game ends.
     Runners will try to walk towards the chaser if they find themselves more than 11 (10 + 1) blocks away from the
     chaser.

### Low priority
