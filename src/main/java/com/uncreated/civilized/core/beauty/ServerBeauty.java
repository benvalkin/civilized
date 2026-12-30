package com.uncreated.civilized.core.beauty;

import com.uncreated.civilized.neoforge.registration.attachments.DataAttachments;
import net.minecraft.server.level.ServerLevel;

public class ServerBeauty {

   public static BeautyMap get(ServerLevel level) {
      return level.getData(DataAttachments.BEAUTY_MAP);
   }
}
