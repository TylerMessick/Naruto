package com.tylermessick.shinobipath.client.spell;

import com.tylermessick.shinobipath.entity.SpellFx;

/** Draws one SpellFx kind each frame. Register with {@link SpellKinds#register}. */
@FunctionalInterface
public interface SpellDraw {
    void draw(SpellFx fx, FxCanvas c);
}
