package com.github.laxika.magicalvibes.model.effect;

/**
 * The players {@code players} names can't activate planeswalkers' loyalty abilities: every player by default (The
 * Immortal Sun), or the opponents of the player a resolution floated it on ({@link GrantStaticEffectToPlayerEffect}, Revel in
 * Silence).
 *
 * @param players who is restricted, judged as the restriction is checked
 */
public record PlaneswalkerLoyaltyAbilitiesCantBeActivatedEffect(PlayerSubject players) implements CardEffect {

    public PlaneswalkerLoyaltyAbilitiesCantBeActivatedEffect {
        if (!(players instanceof PlayerSubject.Each)) {
            throw new IllegalArgumentException("Unsupported players for a static restriction: " + players);
        }
    }

    public PlaneswalkerLoyaltyAbilitiesCantBeActivatedEffect() {
        this(Subjects.eachPlayer());
    }
}
