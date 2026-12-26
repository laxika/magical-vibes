package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Progress state for Eumidian Wastewaker's attack trigger beside the players it asks ({@link PlayersAsked}): what the
 * player being asked chose to do, and how far the discards and the sacrifice are once everyone has chosen.
 */
@InCopies(InCopies.Treatment.COPIED)
public class EumidianWastewakerState implements ChosenModeHolder {

    public boolean active;
    public String chosenMode;
    /** Whether the chosen cards' discard has begun; the sacrifice follows once its questions are answered. */
    public boolean discarding;
    /** Whether the chosen permanents' sacrifice has begun (the discards are done by then). */
    public boolean sacrificing;
    /** The discarded cards and the cards of the sacrificed permanents, looked for in graveyards once all are gone. */
    public final List<UUID> cardIds = new ArrayList<>();

    public void reset() {
        active = false;
        chosenMode = null;
        discarding = false;
        sacrificing = false;
        cardIds.clear();
    }

    @Override
    public void recordChosenMode(String mode) {
        chosenMode = mode;
    }
}
