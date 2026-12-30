package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaSpentOnCast;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;

import java.util.stream.Stream;

/** Finds the mana spent to cast the source of a spell or ability, which its "spent to cast this spell" text reads. */
final class SourceCastMana {

    private SourceCastMana() {
    }

    /**
     * What mana was spent to cast the source. A permanent has what the spell it was recorded as it resolved into it
     * (CR 400.7d), also as it last existed. For a source that isn't a permanent it is the spell with
     * {@code sourceCard}: {@code entry} itself, the {@code triggeringSpell} of its own cast trigger as that triggered,
     * also once the spell has left the stack (CR 608.2h), or else the one on the stack or resolving.
     */
    static ManaSpentOnCast of(GameData gameData, Permanent sourcePermanent, Card sourceCard, StackEntry entry,
                              StackEntry triggeringSpell) {
        if (sourcePermanent != null) {
            return sourcePermanent.getManaSpentOnCast();
        }
        if (sourceCard == null) {
            return ManaSpentOnCast.NONE;
        }
        if (isSpell(entry, sourceCard)) {
            return entry.getManaSpentOnCast();
        }
        if (isSpell(triggeringSpell, sourceCard)) {
            return triggeringSpell.getManaSpentOnCast();
        }
        return Stream.concat(gameData.stack.stream(),
                        Stream.of(gameData.resolvingEntry, gameData.pendingEffectResolutionEntry))
                .filter(spell -> isSpell(spell, sourceCard))
                .findFirst().map(StackEntry::getManaSpentOnCast).orElse(ManaSpentOnCast.NONE);
    }

    private static boolean isSpell(StackEntry entry, Card card) {
        return entry != null && !StackEntryType.ABILITIES.contains(entry.getEntryType()) && entry.getCard() != null
                && entry.getCard().getId().equals(card.getId());
    }
}
