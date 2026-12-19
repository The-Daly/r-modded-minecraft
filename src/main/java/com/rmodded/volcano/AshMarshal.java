package com.rmodded.volcano;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.Level;

/** A distinct, fire-immune summit guardian; existing named husks retain their saved identity. */
final class AshMarshal extends Husk {
    AshMarshal(EntityType<? extends Husk> type, Level level) { super(type,level); }
}
