package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.DamageMatch;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * Judges whether one source's damage to one recipient is damage a {@link DamageMatch} covers, as it would be dealt. It
 * only reads the game, and leaves whether the damage can be prevented to its caller.
 */
@Component
@RequiredArgsConstructor
public class DamageMatcher {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;

    /**
     * The ability a match belongs to.
     *
     * @param permanent    the permanent with it, or {@code null} for an emblem's or a plane's
     * @param permanentId  that permanent's id, kept once a resolved effect's source left the battlefield, or {@code null}
     * @param card         the permanent's, plane's or emblem's card, or {@code null}
     * @param controllerId "you"
     */
    public record Holder(Permanent permanent, UUID permanentId, Card card, UUID controllerId) {
    }

    /**
     * One source's damage to one recipient.
     *
     * @param playerId           the recipient, or {@code null} when it is {@code permanent}
     * @param permanent          the recipient, or {@code null} when it is {@code playerId}
     * @param permanentControllerId the controller of {@code permanent}
     * @param entry              the damage's stack entry, read for the source's last-known state
     * @param sourceCard         the card dealing the damage
     * @param explicitSource     the permanent dealing it (a fight or bite, combat) or the entry's live source, or
     *                           {@code null}
     * @param sourceControllerId the source's controller
     * @param combat             whether it is combat damage
     * @param dealtByEntry       whether the stack entry deals it itself rather than a permanent it makes deal damage
     * @param sourceColors       the source's colors as a source of damage (after Ghostly Flame)
     */
    public record Damage(UUID playerId, Permanent permanent, UUID permanentControllerId, StackEntry entry,
                         Card sourceCard, Permanent explicitSource, UUID sourceControllerId, boolean combat,
                         boolean dealtByEntry, Set<CardColor> sourceColors) {
    }

    /** Whether {@code match}, read for {@code holder}'s ability, covers {@code damage}. */
    public boolean matches(GameData gameData, Holder holder, DamageMatch match, Damage damage) {
        return match.damage().covers(damage.combat())
                && (match.sourceId() == null || isDealtBy(gameData, damage, match.sourceId())
                && !isCastAgain(gameData, match, damage))
                && coversRecipient(gameData, holder, match, damage)
                && coversSourceKind(match, damage)
                && (match.spell() == null || isDealtBySpell(gameData, holder, match.spell(), damage))
                && (!match.sourceOfChosenColor() || isOfChosenColor(holder, damage))
                && (match.sourceControllers() == null || SubjectResolutionService.namesPlayer(gameData, holder.permanent(),
                holder.controllerId(), damage.sourceControllerId(), match.sourceControllers()))
                && relates(gameData, match.relation(), damage)
                && coversSource(gameData, holder, match, damage);
    }

    /**
     * Whether the object {@code sourceId} deals {@code damage}: a permanent, wherever it is now, a spell, or the card an
     * ability of another object has deal it.
     */
    public boolean isDealtBy(GameData gameData, Damage damage, UUID sourceId) {
        StackEntry entry = damage.entry();
        if (anotherObjectDealsEntryDamage(gameData, damage)) {
            Permanent dealer = gameQueryService.findPermanentById(gameData, sourceId);
            return dealer != null ? dealer.getCard() == entry.getDamageSourceCard()
                    : sourceId.equals(entry.getDamageSourceCard().getId());
        }
        if (damage.explicitSource() != null) {
            return sourceId.equals(damage.explicitSource().getId());
        }
        if (entry == null) {
            return false;
        }
        return sourceId.equals(entry.getSourcePermanentId())
                || entry.getSourcePermanentId() == null && (entry.isIdentifiedBy(sourceId)
                || entry.getEffectiveDamageSourceCard() != null
                && sourceId.equals(entry.getEffectiveDamageSourceCard().getId()));
    }

    /** Whether the spell dealing {@code damage} is another cast of the card of the one {@code match} names (CR 400.7). */
    private boolean isCastAgain(GameData gameData, DamageMatch match, Damage damage) {
        if (match.sourceStay() < 0 || !gameQueryService.isDealtBySpell(damage.entry())) {
            return false;
        }
        long stay = damage.entry().getResolvedSpellStay();
        return match.sourceStay() != (stay >= 0 ? stay : gameData.graveyardEntryVersion(match.sourceId()));
    }

    private boolean isDealtBySpell(GameData gameData, Holder holder, CardPredicate spell, Damage damage) {
        return predicateEvaluationService.matchesCardPredicate(damage.entry().getEffectiveDamageSourceCard(), spell,
                holder.card() == null ? null : holder.card().getId(), gameData, damage.sourceControllerId());
    }

    private boolean coversRecipient(GameData gameData, Holder holder, DamageMatch match, Damage damage) {
        if (damage.permanent() == null) {
            return match.players() != null && SubjectResolutionService.namesPlayer(gameData, holder.permanent(),
                    holder.controllerId(), damage.playerId(), match.players());
        }
        return match.permanents() != null && gameQueryService.staticSubjectNames(gameData, holder.permanent(),
                holder.controllerId(), damage.permanentControllerId(), damage.permanent(), match.permanents());
    }

    private boolean coversSourceKind(DamageMatch match, Damage damage) {
        if (match.sourceKind() == DamageMatch.SourceKind.ANY) {
            return true;
        }
        if (!damage.dealtByEntry() || !gameQueryService.isDealtBySpell(damage.entry())) {
            return false;
        }
        return match.sourceKind() == DamageMatch.SourceKind.SPELL
                || damage.entry().getEntryType() == StackEntryType.INSTANT_SPELL
                || damage.entry().getEntryType() == StackEntryType.SORCERY_SPELL;
    }

    private static boolean isOfChosenColor(Holder holder, Damage damage) {
        return holder.permanent() != null && holder.permanent().getChosenColor() != null
                && damage.sourceColors() != null
                && damage.sourceColors().contains(holder.permanent().getChosenColor());
    }

    private boolean relates(GameData gameData, DamageMatch.Relation relation, Damage damage) {
        return switch (relation) {
            case ANY -> true;
            case TARGETS_RECIPIENT -> {
                UUID recipientId = damage.permanent() != null ? damage.permanent().getId() : damage.playerId();
                yield !damage.combat() && damage.entry() != null && !damage.entry().isNonTargeting()
                        && (recipientId.equals(damage.entry().getTargetId())
                        || damage.entry().getTargetIds().contains(recipientId));
            }
            case SHARES_A_COLOR_WITH_RECIPIENT -> {
                UUID sourceId = damage.explicitSource() != null ? damage.explicitSource().getId()
                        : damage.entry() == null ? null : damage.entry().getSourcePermanentId();
                yield damage.permanent() != null && !damage.permanent().getId().equals(sourceId)
                        && damage.sourceColors() != null
                        && gameQueryService.getEffectiveColors(gameData, damage.permanent()).stream()
                        .anyMatch(damage.sourceColors()::contains);
            }
        };
    }

    private boolean coversSource(GameData gameData, Holder holder, DamageMatch match, Damage damage) {
        return match.sources() == null || isFrom(gameData, holder, match.sources(), damage);
    }

    /** Whether {@code damage}'s source matches {@code sources}, read for {@code holder}'s ability. */
    boolean isFrom(GameData gameData, Holder holder, PermanentPredicate sources, Damage damage) {
        if (damage.sourceCard() != null && damage.sourceCard().getType() == CardType.EMBLEM) {
            return matchesNoCharacteristics(sources);
        }
        FilterContext context = FilterContext.of(gameData).withSourceControllerId(holder.controllerId());
        if (holder.card() != null) {
            context = context.withSourceCardId(holder.card().getId());
        }
        if (holder.permanentId() != null) {
            context = context.withSourcePermanentId(holder.permanentId());
        }
        if (holder.permanent() != null) {
            context = context.withSourcePermanentSnapshot(holder.permanent());
        }
        if (anotherObjectDealsEntryDamage(gameData, damage)) {
            // The entry's permanent isn't what deals the damage (Blazing Torch, granted to the creature it equips, deals
            // its own damage): the filter judges the card that does.
            return gameQueryService.matchesDamageSourcePredicate(gameData, null, damage.entry().getDamageSourceCard(),
                    null, sources, context, context);
        }
        return gameQueryService.matchesDamageSourcePredicate(gameData, damage.entry(), damage.sourceCard(),
                damage.explicitSource(), sources, context, context);
    }

    /**
     * Whether {@code filter} matches an emblem, which has no characteristics but its abilities (CR 114.3): only what it
     * is not ("non-Human sources") can say so.
     */
    private static boolean matchesNoCharacteristics(PermanentPredicate filter) {
        return switch (filter) {
            case PermanentNotPredicate not -> !matchesNoCharacteristics(not.predicate());
            case PermanentAllOfPredicate all -> all.predicates().stream().allMatch(DamageMatcher::matchesNoCharacteristics);
            case PermanentAnyOfPredicate any -> any.predicates().stream().anyMatch(DamageMatcher::matchesNoCharacteristics);
            default -> false;
        };
    }

    /**
     * Whether the stack entry deals the damage itself but through a card other than its own permanent's (an ability an
     * Equipment granted that names the Equipment as the source, an Aura's trigger that has the enchanted permanent deal
     * it), so that permanent is not the damage's source.
     */
    private boolean anotherObjectDealsEntryDamage(GameData gameData, Damage damage) {
        StackEntry entry = damage.entry();
        if (!damage.dealtByEntry() || entry == null || entry.getDamageSourceCard() == null
                || entry.getSourcePermanentId() == null) {
            return false;
        }
        Permanent entrySource = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (entrySource == null) {
            entrySource = entry.getSourcePermanentSnapshot();
        }
        return entrySource != null && entry.getDamageSourceCard() != entrySource.getCard();
    }
}
