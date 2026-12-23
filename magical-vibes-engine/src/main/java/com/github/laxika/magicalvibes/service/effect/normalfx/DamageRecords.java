package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.rules.DamageRecord;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Builds the {@link DamageRecord}s of the turn's damage history where damage is dealt, after every replacement and
 * prevention effect applied to it, and records them as occurrences of their own so a question asked halfway through a
 * resolution sees the damage it has already dealt. A source and a recipient are snapshotted as the damage is dealt:
 * a permanent on the battlefield with its characteristics as the layers leave them, one that has left with the
 * last-known information its stack object kept (CR 608.2h).
 */
public final class DamageRecords {

    private DamageRecords() {
    }

    /** Records {@code damage} in the turn's history; damage of 0 is not dealt and is not recorded. */
    public static void record(GameData gameData, DamageRecord damage) {
        if (damage.amount() > 0) {
            gameData.rulesEvents.occur(damage);
        }
    }

    /**
     * The source of noncombat damage {@code entry} deals: {@code explicitSource} when a permanent deals it in the
     * resolution's place (a fight, a bite), else the stack object's source permanent, else the spell or ability card.
     * Equipment granting a creature the ability that deals the damage (Razor Boomerang) is the source's card, though
     * the damage is keyed by the creature.
     */
    public static DamageRecord.Source noncombatSource(GameQueryService gameQueryService, GameData gameData,
                                                      StackEntry entry, Permanent explicitSource,
                                                      UUID controllerId) {
        Permanent permanent = explicitSource;
        UUID permanentId = explicitSource != null ? explicitSource.getId() : entry.getSourcePermanentId();
        if (permanent == null && permanentId != null) {
            permanent = gameQueryService.findPermanentById(gameData, permanentId);
        }
        boolean otherObject = explicitSource == null && permanent != null && entry.getDamageSourceCard() != null
                && entry.getDamageSourceCard() != permanent.getCard();
        boolean onBattlefield = permanent != null && !otherObject
                && gameQueryService.findPermanentById(gameData, permanent.getId()) != null;
        Card card;
        String name;
        Set<CardColor> colors;
        Permanent departed = onBattlefield || permanentId == null || otherObject ? null
                : departed(gameData, permanentId, explicitSource == null ? entry.getDamageSourceCard() : null);
        if (onBattlefield) {
            card = snapshotCard(gameQueryService, gameData, permanent);
            name = nameToCompare(gameQueryService.namesOf(gameData, permanent));
            colors = gameQueryService.getEffectiveColors(gameData, permanent);
        } else if (departed != null) {
            card = departed.getCard();
            name = departed.isFaceDown() ? null : nameToCompare(CardNames.of(card));
            colors = gameData.colorsOf(card);
        } else {
            card = explicitSource != null ? explicitSource.getCard() : entry.getEffectiveDamageSourceCard();
            name = nameToCompare(CardNames.of(card));
            colors = card == null ? Set.of() : gameData.colorsOf(card);
        }
        UUID sourceId = permanentId != null ? permanentId : entry.getCard().getId();
        Permanent commanderCheck = permanent != null ? permanent : entry.getSourcePermanentSnapshot();
        boolean commander = permanentId != null && commanderCheck != null
                && !gameData.commanderCardsOf(commanderCheck).isEmpty();
        StackEntryType entryType = entry.getEntryType();
        boolean spell = entryType == StackEntryType.INSTANT_SPELL || entryType == StackEntryType.SORCERY_SPELL
                || entry.isSpellDamageContinuation();
        return new DamageRecord.Source(sourceId, permanentId, card, name,
                gameQueryService.getDamageSourceColors(gameData, colors),
                controllerId != null ? controllerId : entry.getControllerId(), entryType, entry.isCopy(), spell,
                commander);
    }

    /**
     * The name a source is recorded with, {@code null} without one: {@link CardNames#EVERY} for one with all card names.
     * The first of two is enough, since no other card has only the second.
     */
    private static String nameToCompare(List<String> names) {
        return names.isEmpty() ? null : names.getFirst();
    }

    /**
     * The permanent {@code permanentId} as it last existed on the battlefield, with its characteristics then (CR
     * 608.2h), or {@code null}: it hasn't left, or {@code dealingCard} deals the damage instead and isn't its card.
     */
    private static Permanent departed(GameData gameData, UUID permanentId, Card dealingCard) {
        Permanent departed = ConditionEvaluationService.lastKnownPermanent(gameData, permanentId);
        return departed == null || dealingCard != null && !dealingCard.getId().equals(departed.getCard().getId())
                ? null : departed;
    }

    /**
     * The source of combat damage: the permanent {@code source} as it deals the damage, read on the battlefield, or as
     * given when it is no longer there.
     */
    public static DamageRecord.Source combatSource(GameQueryService gameQueryService, GameData gameData,
                                                   UUID sourceId, Permanent source, UUID controllerId) {
        Permanent live = sourceId == null ? null : gameQueryService.findPermanentById(gameData, sourceId);
        if (live == null && source != null && gameQueryService.findPermanentById(gameData, source.getId()) != null) {
            live = source;
        }
        Permanent departed = live == null && source != null ? departed(gameData, source.getId(), null) : null;
        if (departed != null) {
            source = departed;
        }
        Card card;
        String name;
        Set<CardColor> colors;
        if (live != null) {
            card = snapshotCard(gameQueryService, gameData, live);
            name = nameToCompare(gameQueryService.namesOf(gameData, live));
            colors = gameQueryService.getEffectiveColors(gameData, live);
        } else {
            card = source == null ? null : source.getCard();
            name = card == null || source.isFaceDown() ? null : nameToCompare(CardNames.of(card));
            colors = card == null ? Set.of() : gameData.colorsOf(card);
        }
        Permanent known = live != null ? live : source;
        UUID id = sourceId != null ? sourceId : known == null ? null : known.getId();
        if (controllerId == null && id != null) {
            controllerId = gameQueryService.findPermanentController(gameData, id);
        }
        boolean commander = known != null && !gameData.commanderCardsOf(known).isEmpty();
        return new DamageRecord.Source(id, id, card, name, gameQueryService.getDamageSourceColors(gameData, colors),
                controllerId, null, false, false, commander);
    }

    /** The permanent {@code target} as it is dealt damage. */
    public static DamageRecord.Recipient recipient(GameQueryService gameQueryService, GameData gameData,
                                                   Permanent target) {
        return new DamageRecord.Recipient(null, target.getId(), target.getCard().getId(),
                gameQueryService.findPermanentController(gameData, target.getId()),
                gameQueryService.isCreature(gameData, target), gameQueryService.isPlaneswalker(gameData, target));
    }

    /**
     * {@code permanent}'s characteristics as the layers leave them: its effective card types, supertypes and
     * subtypes, every creature type for a changeling (CR 702.73a).
     */
    public static Card snapshotCard(GameQueryService gameQueryService, GameData gameData, Permanent permanent) {
        Card card = permanent.getCard().createRuntimeCopy();
        Set<CardType> types = gameQueryService.getEffectiveCardTypes(gameData, permanent);
        if (!types.isEmpty()) {
            CardType printed = permanent.getCard().getType();
            card.setType(printed != null && types.contains(printed) ? printed : types.iterator().next());
            card.setAdditionalTypes(EnumSet.copyOf(types));
        }
        card.setSupertypes(Arrays.stream(CardSupertype.values())
                .filter(supertype -> gameQueryService.hasEffectiveSupertype(gameData, permanent, supertype))
                .collect(Collectors.toSet()));
        Set<CardSubtype> subtypes = EnumSet.noneOf(CardSubtype.class);
        subtypes.addAll(gameQueryService.getEffectiveSubtypes(gameData, permanent));
        if (gameQueryService.hasKeyword(gameData, permanent, Keyword.CHANGELING)) {
            for (CardSubtype subtype : CardSubtype.values()) {
                if (gameQueryService.isCreatureSubtype(subtype)) {
                    subtypes.add(subtype);
                }
            }
        }
        card.setSubtypes(List.copyOf(subtypes));
        return card;
    }
}
