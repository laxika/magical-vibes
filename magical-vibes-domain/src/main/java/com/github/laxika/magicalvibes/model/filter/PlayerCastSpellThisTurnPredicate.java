package com.github.laxika.magicalvibes.model.filter;

import java.util.Objects;

/**
 * Matches players who cast at least one spell matching {@code spellFilter} this turn, judged on the spells as they were
 * cast ({@code GameData.getSpellsCastThisTurn}): "each opponent who cast a spell this turn with the same name as that
 * card" ({@link CardNamedPredicate}, Grim Reminder), "a player who cast a sorcery spell this turn".
 *
 * @param spellFilter the spells that count
 */
public record PlayerCastSpellThisTurnPredicate(CardPredicate spellFilter) implements PlayerPredicate {

    public PlayerCastSpellThisTurnPredicate {
        Objects.requireNonNull(spellFilter, "spellFilter");
    }
}
