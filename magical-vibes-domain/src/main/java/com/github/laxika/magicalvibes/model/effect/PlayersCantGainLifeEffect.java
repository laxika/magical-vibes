package com.github.laxika.magicalvibes.model.effect;

/**
 * Static effect: the players {@code players} names can't gain life: every player by default, the opponents of this
 * permanent's controller ({@link Subjects#eachOpponent()}, Erebos, God of the Dead) or the player it enchants
 * ({@link Subjects#enchantedPlayer()}, Grievous Wound). Floated on a player by a resolution
 * ({@link GrantStaticEffectToPlayerEffect}: Skullcrack, Atarka's Command, Stigma Lasher), it names its players from
 * that player ({@link Subjects#you()}: that player). Life loss and damage still apply normally; only life gain is
 * prevented.
 *
 * @param players who is restricted, judged as the restriction is checked
 */
public record PlayersCantGainLifeEffect(PlayerSubject players) implements CardEffect {

    public PlayersCantGainLifeEffect {
        if (!(players instanceof PlayerSubject.Each || players instanceof PlayerSubject.You
                || players instanceof PlayerSubject.EnchantedPlayer)) {
            throw new IllegalArgumentException("Unsupported players for a static restriction: " + players);
        }
    }

    public PlayersCantGainLifeEffect() {
        this(Subjects.eachPlayer());
    }
}
