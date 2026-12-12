package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;
import java.util.UUID;

/**
 * "Choose an opponent", "choose a player": as the effect resolves its controller, or the player {@code chooser} names,
 * chooses one of the players named, unasked when there is only one. A CHOOSE step:
 * {@code Subjects.playersThisWay(StepKind.CHOOSE)} is that player.
 *
 * @param players who may be chosen; nobody here is targeted
 * @param label   what is chosen, for the prompt ("an opponent")
 * @param chooser who chooses: {@code null} for the controller; "target opponent chooses a player" is
 *                {@code Subjects.targetPlayer()}, the target this effect declares; "they choose another player" after
 *                a player's event is {@code Subjects.triggeringPlayer()}
 * @param withTargets whether the player is chosen with the targets, as the ability is activated (CR 601.2c, 602.2b),
 *                    instead of as the effect resolves: "up to four target basic land cards from a player's graveyard"
 *                    names that player even with no card targeted (Lodestone Bauble's ruling). The activation asks the
 *                    chooser among {@code players} (read with the announced targets) before anyone gets priority and
 *                    fixes the answer on the stack entry, where this step records it, unasked, as it resolves
 */
public record ChoosePlayerEffect(PlayerSubject players, String label, PlayerSubject chooser, boolean withTargets)
        implements CardEffect {

    public ChoosePlayerEffect {
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(label, "label");
        if (players.declaresTarget()) {
            throw new IllegalArgumentException("A player chosen as the effect resolves is no target: " + players);
        }
    }

    public ChoosePlayerEffect(PlayerSubject players, String label, PlayerSubject chooser) {
        this(players, label, chooser, false);
    }

    public ChoosePlayerEffect(PlayerSubject players, String label) {
        this(players, label, null);
    }

    /** "Choose an opponent". */
    public static ChoosePlayerEffect opponent() {
        return new ChoosePlayerEffect(Subjects.eachOpponent(), "an opponent");
    }

    /** "[chooser] chooses [one of players]". */
    public ChoosePlayerEffect chosenBy(PlayerSubject chooser) {
        return new ChoosePlayerEffect(players, label, Objects.requireNonNull(chooser, "chooser"), withTargets);
    }

    /** "A player" chosen with the targets as the ability is activated, not as it resolves (CR 601.2c, 602.2b). */
    public ChoosePlayerEffect chosenWithTargets() {
        return new ChoosePlayerEffect(players, label, chooser, true);
    }

    /** This choice with its answer fixed: {@code playerId} is chosen, unasked, as it resolves. */
    public ChoosePlayerEffect fixedTo(UUID playerId) {
        return new ChoosePlayerEffect(Subjects.player(playerId), label);
    }

    @Override
    public TargetSpec targetSpec() {
        // The targeted chooser is made to choose (Choose Your Champion's "target opponent chooses a player").
        return chooser != null && chooser.declaresTarget()
                ? TargetSpec.harmful(TargetPredicates.player()) : TargetSpec.NONE;
    }
}
