package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

import java.util.UUID;

/**
 * Engine-built follow-up that creates the supplied token profile for a player fixed by id as an earlier part of the
 * resolution decided it (Endure's chooser, Erestor of the Council's opponents who chose differently), where no
 * {@link PlayerSubject} names that player. Its handler creates through {@code CreateTokenEffect}'s path. A card names
 * its token's creator with {@link CreateTokenEffect#forController(PlayerSubject)} instead.
 */
public record CreateTokenForPlayerEffect(UUID playerId, CreateTokenEffect token)
        implements TokenCreatingEffect {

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
