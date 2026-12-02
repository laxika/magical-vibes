package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

/**
 * "[That attacking player / you] creates a tapped [token] that's attacking that player": creates the wrapped tapped and
 * attacking token under the control of the player whose attack caused the trigger, attacking the player that attack
 * was aimed at, with no choice (Combat Calligrapher, Ellie, Brick Master, Soaring Lightbringer).
 *
 * <p>The player is read from what the trigger's matcher recorded on the stack entry: the triggering permanent's
 * controller when one was recorded, else the entry's non-targeting player, else the entry's controller. Any other
 * "that player creates" is {@link CreateTokenEffect#forController(PlayerSubject)}; this stays until
 * {@code CreateTokenEffect} can name what its attacking tokens attack.
 *
 * @param token token blueprint to create, tapped and attacking
 */
public record CreateTokenForTriggeringPlayerEffect(CreateTokenEffect token) implements TokenCreatingEffect {

    @Override
    public DynamicAmount tokenAmount() {
        return token.amount();
    }

    @Override
    public CardType tokenType() {
        return token.primaryType();
    }

    @Override
    public int tokenPower() {
        return token.tokenPower();
    }

    @Override
    public int tokenToughness() {
        return token.tokenToughness();
    }
}
