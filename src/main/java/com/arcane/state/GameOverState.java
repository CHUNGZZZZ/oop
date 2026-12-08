package com.arcane.state;

import com.arcane.core.Game;
import com.arcane.core.World;
import com.arcane.fx.Palette;
import com.arcane.system.I18n;

import java.awt.Color;

/** Displayed when the player's hit points fall to zero. */
public final class GameOverState extends EndState {
    public GameOverState(Game game, World world, boolean newBest) {
        super(game, world, newBest);
    }

    @Override
    protected String heading() {
        return I18n.t("end.gameover.title");
    }

    @Override
    protected String subtitle() {
        return I18n.t("end.gameover.sub");
    }

    @Override
    protected Color accent() {
        return Palette.HP_RED;
    }
}
