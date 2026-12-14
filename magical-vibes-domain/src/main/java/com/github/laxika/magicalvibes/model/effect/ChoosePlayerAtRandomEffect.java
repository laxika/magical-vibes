package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "Choose an opponent at random": one of the players {@code players} names, picked at random once as the effect
 * resolves. A random pick is a step and no subject, so every later step reads the same player:
 * {@code Subjects.playersThisWay(StepKind.CHOOSE)} ("that player"). It records {@code StepKind.CHOOSE}.
 *
 * @param players among which players
 * @param hostFor when set, only the players every permanent it names could be attached to ({@link #thatCanHost});
 *                {@code null} for any of {@code players}
 */
public record ChoosePlayerAtRandomEffect(PlayerSubject players, PermanentSubject hostFor) implements CardEffect {

    public ChoosePlayerAtRandomEffect {
        Objects.requireNonNull(players, "players");
        if (players.declaresTarget()) {
            throw new IllegalArgumentException("A player chosen at random is no target: " + players);
        }
        if (hostFor != null && hostFor.declaresTarget()) {
            throw new IllegalArgumentException("The attachments a chosen player hosts are named, not targeted: "
                    + hostFor);
        }
    }

    public ChoosePlayerAtRandomEffect(PlayerSubject players) {
        this(players, null);
    }

    /**
     * Only the players every permanent {@code attachments} names could be attached to, judged by the attach verb's
     * legality (an Aura's enchant ability and protection, CR 701.3a, 702.16c): "attach this Aura to another one of your
     * opponents chosen at random" (Maddening Hex) is this choice followed by
     * {@code AttachSourceEquipmentToTargetCreatureEffect.toPlayer(source(), playersThisWay(CHOOSE))}. With no such
     * player, or no attachment, nobody is chosen.
     */
    public ChoosePlayerAtRandomEffect thatCanHost(PermanentSubject attachments) {
        return new ChoosePlayerAtRandomEffect(players, Objects.requireNonNull(attachments, "attachments"));
    }
}
