package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "[Player] loses the game": each player {@code player} names as the effect resolves loses the game. The no-argument
 * form is {@link Subjects#you()}, the controller of the resolving ability ("you lose the game", Immortal Coil's
 * empty-graveyard loss). Other forms: {@link Subjects#targetPlayer()} for "target player [opponent] loses the game"
 * (Door to Nothingness; the card's target filter narrows it to an opponent, Mirrodin Besieged), the only form that
 * targets, with a harmful player target; {@link Subjects#triggeringPlayer()} for "that player loses the game" after
 * a "deals [combat] damage to a player" trigger (Phage the Untouchable, Vessel of the All-Consuming), the player the
 * trigger recorded; {@code ownerOf(triggering())} for "when that creature dies, its owner loses the game" (The Deck
 * of Many Things); {@link Subjects#enchantedPlayer()} for "enchanted player loses the game" (Sinner's Judgment). Over
 * several players each of them loses ("each player this creature attacked this turn loses the game":
 * {@code matching(eachPlayer(), new PlayerAttackedBySourceThisTurnPredicate())}, Angel of Destiny).
 */
public record ControllerLosesGameEffect(PlayerSubject player) implements CardEffect {

    public ControllerLosesGameEffect {
        Objects.requireNonNull(player, "player");
    }

    public ControllerLosesGameEffect() {
        this(Subjects.you());
    }

    @Override
    public TargetSpec targetSpec() {
        return player.declaresTarget()
                ? TargetSpec.harmful(TargetPredicates.player())
                : TargetSpec.NONE;
    }
}
