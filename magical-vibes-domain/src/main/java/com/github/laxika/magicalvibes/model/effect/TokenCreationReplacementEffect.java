package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import java.util.Collection;
import java.util.Objects;
import java.util.UUID;

/** A static replacement that changes the count of matching created tokens: a multiplier or Halving Season's halving. */
public interface TokenCreationReplacementEffect extends CardEffect {

    /** The token subtype this replacement applies to, or {@code null} for every token. */
    CardSubtype affectedSubtype();

    /** Applies this replacement to the current count of tokens in the creation event. */
    int replaceTokenCount(int currentCount);

    /** Whether this replacement applies to token creation events controlled by any player. */
    default boolean appliesToAllPlayers() {
        return false;
    }

    /** Whether this replacement applies to tokens created by the given player. */
    default boolean appliesToTokenCreator(UUID sourceControllerId, UUID tokenCreatorId) {
        return appliesToAllPlayers() || Objects.equals(sourceControllerId, tokenCreatorId);
    }

    default boolean appliesTo(Collection<CardSubtype> tokenSubtypes) {
        return affectedSubtype() == null
                || (tokenSubtypes != null && tokenSubtypes.contains(affectedSubtype()));
    }
}
