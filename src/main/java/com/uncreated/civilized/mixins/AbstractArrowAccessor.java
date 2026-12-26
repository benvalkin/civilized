package com.uncreated.civilized.mixins;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

/** Mixin accessor because {@code} baseDamage was made private for some reason in */
@Mixin(AbstractArrow.class)
public interface AbstractArrowAccessor {

   @Accessor("baseDamage")
   double civilized$getBaseDamage();
}
