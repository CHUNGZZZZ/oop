package com.arcane.state;

import com.arcane.core.Game;
import com.arcane.core.World;
import com.arcane.fx.Palette;
import com.arcane.system.I18n;

import java.awt.Color;

/** Displayed when the player survives the full run and defeats the Boss Golem. */
public final class VictoryState extends EndState {
    public VictoryState(Game game, World world, boolean newBest) {
        super(game, world, newBest);
    }

    @Override
    protected String heading() {
        return I18n.t("end.victory.title");
    }

    @Override
    protected String subtitle() {
        return I18n.t("end.victory.sub");
    }

    @Override
    protected Color accent() {
        return Palette.GOLD;
    }
}
