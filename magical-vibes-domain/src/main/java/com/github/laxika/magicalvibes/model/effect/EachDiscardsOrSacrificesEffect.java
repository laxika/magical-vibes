package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "You and defending player each discard a card or sacrifice a permanent" (Eumidian Wastewaker): each player
 * {@code players} names, in turn order from the active player, chooses one of the two and the card or permanent (a
 * player who can do only one of them does that, one who can do neither does nothing); once all have chosen, the
 * discards and the sacrifices happen together (CR 101.4). They are the next two steps of the resolution, so the steps
 * after read {@code StepKind.DISCARD} and {@code StepKind.SACRIFICE}: "for each land card put into a graveyard this
 * way" is a {@code CardSubjectCount} over both.
 *
 * @param players who each discard or sacrifice
 */
public record EachDiscardsOrSacrificesEffect(PlayerSubject players) implements CardEffect {

    public EachDiscardsOrSacrificesEffect {
        Objects.requireNonNull(players, "players");
        if (players.declaresTarget()) {
            throw new IllegalArgumentException("Each of several players is no target: " + players);
        }
    }
}
