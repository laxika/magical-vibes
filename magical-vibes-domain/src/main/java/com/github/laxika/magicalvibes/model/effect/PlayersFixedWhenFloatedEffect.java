package com.github.laxika.magicalvibes.model.effect;

import java.util.function.UnaryOperator;

/**
 * A static rule that names players through a {@link PlayerSubject}, floated on a player by a resolution
 * ({@link GrantStaticEffectToPlayerEffect}): a subject that reads the resolving spell or ability ("target opponent",
 * "that player") is fixed to the players it names as the effect begins, since the floating copy has no stack entry
 * to read later ("until end of turn, you may play the top card of their library", Xanathar, Guild Kingpin). Printed
 * on a permanent or a plane, the same record keeps its subjects and they are judged whenever the rule is applied.
 */
public interface PlayersFixedWhenFloatedEffect extends CardEffect {

    /** This rule with each of its player subjects replaced by {@code fix}'s answer for it. */
    CardEffect withPlayersFixed(UnaryOperator<PlayerSubject> fix);
}
