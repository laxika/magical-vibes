package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.IgnoreOpponentHexproofEffect;
import com.github.laxika.magicalvibes.model.effect.TargetColorMode;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.TargetingSourceKind;
import com.github.laxika.magicalvibes.model.effect.WallOnlyTargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Whether a spell or ability may target a permanent or player at all: shroud, hexproof, protection and every other "can't
 * be the target of". The one answer that casting, activating, putting a triggered ability on the stack, resolving, and the
 * lists offered to players and the AI share. Whether an object is the kind of target the text asks for (its filters and
 * the effects' target specs) isn't judged here.
 */
@Service
@RequiredArgsConstructor
public class TargetabilityService {

    private final GameQueryService gameQueryService;

    /** {@code card} as a spell {@code controllerId} casts, with the targets its card declares. */
    public TargetSource spell(GameData gameData, Card card, UUID controllerId) {
        return spell(gameData, card, controllerId, card.getCastingCostsAndSpellEffects(), card.getTargetFilter());
    }

    /** {@code card} as a spell {@code controllerId} casts for {@code effects} (a chosen mode's), with their filter. */
    public TargetSource spell(GameData gameData, Card card, UUID controllerId, List<CardEffect> effects,
                              TargetFilter filter) {
        List<TargetFilter> groupFilters = card == null ? List.of() : card.getMultiTargetFilters();
        return new TargetSource(TargetSource.Kind.SPELL, card, null, controllerId,
                gameQueryService.getEffectiveCardColors(gameData, card), effects,
                groupFilters.isEmpty() ? asList(filter) : groupFilters);
    }

    /**
     * An activated ability of the object {@code card} is.
     *
     * @param sourcePermanentId the permanent whose ability it is, or {@code null} to look for {@code card}'s own, if any
     */
    public TargetSource activatedAbility(GameData gameData, Card card, UUID sourcePermanentId, UUID controllerId,
                                         List<CardEffect> effects, List<TargetFilter> filters) {
        return ability(gameData, TargetSource.Kind.ACTIVATED, card, sourcePermanentId, null, controllerId,
                effects, filters);
    }

    /** {@code ability} of the object {@code card} is, for {@code effects} (a chosen mode's), with the filters it declares. */
    public TargetSource activatedAbility(GameData gameData, Card card, UUID controllerId, ActivatedAbility ability,
                                         List<CardEffect> effects) {
        return activatedAbility(gameData, card, null, controllerId, effects,
                ability.getMultiTargetFilters().isEmpty() ? asList(ability.getTargetFilter())
                        : ability.getMultiTargetFilters());
    }

    /** As {@link #activatedAbility}, for a triggered ability with one target filter, or {@code null}. */
    public TargetSource triggeredAbility(GameData gameData, Card card, UUID sourcePermanentId, UUID controllerId,
                                         List<CardEffect> effects, TargetFilter filter) {
        return ability(gameData, TargetSource.Kind.TRIGGERED, card, sourcePermanentId, null, controllerId,
                effects, asList(filter));
    }

    /** As above, with the permanent whose ability it is as it is now or, once it left the battlefield, last existed. */
    public TargetSource triggeredAbility(GameData gameData, Card card, Permanent sourcePermanent, UUID controllerId,
                                         List<CardEffect> effects, TargetFilter filter) {
        return ability(gameData, TargetSource.Kind.TRIGGERED, card,
                sourcePermanent == null ? null : sourcePermanent.getId(), sourcePermanent, controllerId, effects,
                asList(filter));
    }

    /** The spell or ability {@code entry} is, for its targets under {@code filter} ({@code null}: none). */
    public TargetSource of(GameData gameData, StackEntry entry, TargetFilter filter) {
        if (!StackEntryType.ABILITIES.contains(entry.getEntryType())) {
            return spell(gameData, castFace(entry), entry.getControllerId(), entry.getEffectsToResolve(), filter);
        }
        return ability(gameData, entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                        ? TargetSource.Kind.ACTIVATED : TargetSource.Kind.TRIGGERED,
                entry.getCard(), entry.getSourcePermanentId(), entry.getSourcePermanentSnapshot(),
                entry.getControllerId(), entry.getEffectsToResolve(), asList(filter));
    }

    private TargetSource ability(GameData gameData, TargetSource.Kind kind, Card card, UUID sourcePermanentId,
                                 Permanent snapshot, UUID controllerId, List<CardEffect> effects,
                                 List<TargetFilter> filters) {
        Permanent permanent = sourcePermanent(gameData, card, sourcePermanentId, snapshot);
        // An ability an Aura gives its creature is the creature's, not the Aura's whose card carries it.
        return new TargetSource(kind, permanent == null ? card : permanent.getCard(), permanent, controllerId,
                permanent == null ? gameQueryService.getEffectiveCardColors(gameData, card)
                        : gameQueryService.getEffectiveColors(gameData, permanent),
                effects, filters);
    }

    private Permanent sourcePermanent(GameData gameData, Card card, UUID sourcePermanentId, Permanent snapshot) {
        UUID cardId = card == null ? null : card.getId();
        if (sourcePermanentId == null) {
            return gameQueryService.findPermanentByCardId(gameData, cardId);
        }
        Permanent live = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (live != null) {
            return live;
        }
        Permanent departed = snapshot != null || cardId == null
                ? snapshot : gameData.turnRecords.departedPermanentSnapshots.get(cardId);
        return departed != null && departed.getId().equals(sourcePermanentId) ? departed : null;
    }

    private static List<TargetFilter> asList(TargetFilter filter) {
        return filter == null ? List.of() : List.of(filter);
    }

    /**
     * The card whose characteristics the spell has on the stack. A spell cast as its Adventure or Omen face has only that
     * face's characteristics (CR 716.3b, 721.3b).
     */
    static Card castFace(StackEntry entry) {
        Card card = entry.getCard();
        if (card != null && (entry.isCastWithOmen() || entry.isCastWithAdventure())) {
            Card printedCard = entry.getPhysicalCard() != null ? entry.getPhysicalCard() : card;
            if (printedCard.getBackFaceCard() != null) {
                return printedCard.getBackFaceCard();
            }
        }
        return card;
    }

    /** Why {@code source} can't target {@code target}, or empty if nothing stops it. */
    public Optional<GameText> reason(GameData gameData, Permanent target, TargetSource source) {
        return gameQueryService.withQueryScope(gameData, () -> reasonInScope(gameData, target, source));
    }

    private Optional<GameText> reasonInScope(GameData gameData, Permanent target, TargetSource source) {
        if (stoppedByPeaceTalks(gameData, source)) {
            return Optional.of(peaceTalksReason());
        }
        String reason = protectionReason(gameData, target, source);
        if (reason == null) {
            reason = untargetableReason(gameData, target, source);
        }
        if (reason == null) {
            reason = restrictionReason(gameData, target, source);
        }
        return reason == null ? Optional.empty()
                : Optional.of(GameText.of(FaceDownVisibility.ref(gameData, target), reason));
    }

    /** Why {@code source} can't target the player, or empty if nothing stops it. */
    public Optional<GameText> playerReason(GameData gameData, UUID playerId, TargetSource source) {
        if (stoppedByPeaceTalks(gameData, source)) {
            return Optional.of(peaceTalksReason());
        }
        String reason = untargetablePlayerReason(gameData, playerId, source);
        return reason == null ? Optional.empty()
                : Optional.of(GameText.plain(gameData.playerIdToName.get(playerId) + reason));
    }

    private boolean stoppedByPeaceTalks(GameData gameData, TargetSource source) {
        return source.kind() != TargetSource.Kind.TRIGGERED && gameQueryService.isPeaceTalksActive(gameData);
    }

    private static GameText peaceTalksReason() {
        return GameText.plain("Players and permanents can't be the targets of spells or activated abilities");
    }

    private String untargetablePlayerReason(GameData gameData, UUID playerId, TargetSource source) {
        if (gameQueryService.playerHasShroud(gameData, playerId)) {
            return " has shroud and can't be targeted";
        }
        String protection = gameQueryService.playerProtectionFrom(gameData, playerId,
                new GameQueryService.ProtectionSource(source.card(), source.permanent(), source.controllerId(),
                        source.colors()));
        if (protection != null) {
            return " has protection from " + protection + " and can't be targeted";
        }
        if (source.controllerId() == null || source.controllerId().equals(playerId)) {
            return null;
        }
        // "Hexproof from [quality]" is a hexproof ability, so an effect that ignores hexproof ignores it too (CR 702.11e).
        String hexproof = gameQueryService.playerHasHexproof(gameData, playerId) ? " has hexproof and can't be targeted"
                : source.colors().stream()
                .filter(color -> gameQueryService.playerHasHexproofFromColor(gameData, playerId, color))
                .findFirst().map(color -> " has hexproof from " + nameOf(color)).orElse(null);
        return hexproof == null
                || ignoresHexproof(gameData, source.controllerId(), IgnoreOpponentHexproofEffect::opponents)
                ? null : hexproof;
    }

    /** Protection from the source or from the spell or ability's controller (CR 702.16b, 702.16k). */
    private String protectionReason(GameData gameData, Permanent target, TargetSource source) {
        if (gameQueryService.hasProtectionFromOpponents(gameData, target, source.controllerId())) {
            return " has protection from the source's controller";
        }
        if (source.isSpell() && !source.colors().isEmpty()
                && gameQueryService.hasProtectionFromColoredSpells(gameData, target)) {
            return " has protection from colored spells";
        }
        if (source.card() == null || !hasProtectionFrom(gameData, target, source)) {
            return null;
        }
        for (CardColor color : source.colors()) {
            if (gameQueryService.hasProtectionFrom(gameData, target, color)) {
                return " has protection from " + nameOf(color);
            }
        }
        if (source.permanent() == null
                && gameQueryService.hasProtectionFromSourceCardTypes(gameData, target, source.card())) {
            return " has protection from " + pluralOf(source.card().getType());
        }
        return " has protection from this source";
    }

    private boolean hasProtectionFrom(GameData gameData, Permanent target, TargetSource source) {
        return source.permanent() == null
                ? gameQueryService.hasProtectionFromSource(gameData, target, source.card(), source.controllerId())
                : gameQueryService.hasProtectionFromSource(gameData, target, source.permanent(), source.colors(),
                source.controllerId());
    }

    private String untargetableReason(GameData gameData, Permanent target, TargetSource source) {
        UUID controllerId = source.controllerId();
        if (gameQueryService.isLandTargetRestricted(gameData, target, controllerId)) {
            return " can't be the target of spells or abilities opponents control";
        }
        if (gameQueryService.hasKeyword(gameData, target, Keyword.SHROUD)
                && !gameData.mayTargetIgnoringShroud(target.getId(), controllerId)) {
            return " has shroud and can't be targeted";
        }
        if (gameQueryService.cantBeChosen(gameData, target)) {
            // Targets are chosen (CR 601.2c).
            return " can't be chosen";
        }
        if (gameQueryService.cantBeAffectedByOwnEffects(gameData, target, controllerId)) {
            return " can't be targeted by its controller's spells or abilities";
        }
        UUID targetControllerId = gameQueryService.findPermanentController(gameData, target.getId());
        if (isOpponent(controllerId, targetControllerId)
                && gameQueryService.hasKeyword(gameData, target, Keyword.HEXPROOF)
                && !ignoresHexproofOf(gameData, target, controllerId)) {
            return " has hexproof and can't be targeted";
        }
        return null;
    }

    /** The restrictions on what may target {@code target}: its own, granted ones, and those its attachments impose. */
    private String restrictionReason(GameData gameData, Permanent target, TargetSource source) {
        UUID targetControllerId = gameQueryService.findPermanentController(gameData, target.getId());
        List<CardEffect> own = gameQueryService.getActiveStaticEffects(gameData, target, targetControllerId);
        String reason = restrictionReason(gameData, own, targetControllerId, source);
        if (reason == null) {
            reason = restrictionReason(gameData,
                    gameQueryService.computeStaticBonus(gameData, target).grantedEffects(), targetControllerId, source);
        }
        if (reason != null) {
            return reason;
        }
        for (GameQueryService.AttachedRestriction attached
                : gameQueryService.attachedPermanentRestrictions(gameData, target)) {
            // The opponents an attachment's own ability names are those of the attachment's controller.
            reason = restrictionReason(gameData, List.of(attached.restriction()),
                    gameQueryService.findPermanentController(gameData, attached.source().getId()), source);
            if (reason != null) {
                return reason;
            }
        }
        for (TargetingRestrictionEffect hexproofFrom : gameQueryService.hexproofVariants(gameData, target)) {
            if (stops(gameData, hexproofFrom, targetControllerId, source)
                    && !ignoresHexproofOf(gameData, target, source.controllerId())) {
                return " has hexproof from " + qualityOf(gameData, hexproofFrom, source);
            }
        }
        if (source.isSpell() && source.card() != null && source.card().isAura()
                && gameQueryService.cantBeTargetedByAuraSpells(gameData, target)) {
            return " can't be enchanted by other Auras";
        }
        return null;
    }

    private String restrictionReason(GameData gameData, Collection<CardEffect> effects, UUID protectedPlayerId,
                                     TargetSource source) {
        for (CardEffect effect : effects) {
            if (effect instanceof WallOnlyTargetingRestrictionEffect && canTargetOnlyWalls(source)) {
                return " can't be targeted by spells or abilities that can target only Walls";
            }
            if (effect instanceof TargetingRestrictionEffect restriction
                    && !CharacteristicState.isHexproofVariant(restriction)
                    && stops(gameData, restriction, protectedPlayerId, source)) {
                return restrictionText(gameData, restriction, source);
            }
        }
        return null;
    }

    /** Whether {@code restriction}, whose "opponents" are {@code protectedPlayerId}'s, covers {@code source}. */
    private boolean stops(GameData gameData, TargetingRestrictionEffect restriction, UUID protectedPlayerId,
                          TargetSource source) {
        if (restriction.kind() == (source.isSpell() ? TargetingSourceKind.ABILITIES : TargetingSourceKind.SPELLS)) {
            return false;
        }
        UUID playerId = restriction.opponentsOf() != null ? restriction.opponentsOf() : protectedPlayerId;
        if (restriction.opponentOnly() && !isOpponent(source.controllerId(), playerId)) {
            return false;
        }
        Set<CardColor> colors = source.colors();
        return switch (restriction.mode()) {
            case ANY -> restriction.sourceCardTypes().isEmpty()
                    || restriction.sourceCardTypes().stream().anyMatch(type -> hasCardType(gameData, source, type));
            case BLOCKED_COLORS -> colors.stream().anyMatch(restriction.colors()::contains);
            case ALLOWED_COLORS_ONLY -> colors.stream().noneMatch(restriction.colors()::contains);
            case MONOCOLORED -> colors.size() == 1;
            case MULTICOLORED -> colors.size() > 1;
        };
    }

    private boolean hasCardType(GameData gameData, TargetSource source, CardType type) {
        if (source.permanent() != null) {
            return gameQueryService.hasEffectiveCardType(gameData, source.permanent(), type);
        }
        return source.card() != null
                && gameQueryService.cardHasType(source.card(), type, gameData, source.controllerId());
    }

    private String restrictionText(GameData gameData, TargetingRestrictionEffect restriction, TargetSource source) {
        if (restriction.mode() == TargetColorMode.ALLOWED_COLORS_ONLY) {
            return " can't be the target of non-" + restriction.colors().stream().map(TargetabilityService::nameOf)
                    .collect(Collectors.joining("/")) + " spells or abilities";
        }
        String quality = qualityOf(gameData, restriction, source);
        String targeting = switch (restriction.kind()) {
            case SPELLS -> quality == null ? "spells" : quality + " spells";
            case ABILITIES -> quality == null ? "abilities" : "abilities from " + quality + " sources";
            case SPELLS_AND_ABILITIES -> quality == null ? "spells or abilities"
                    : quality + " spells or abilities from " + quality + " sources";
        };
        return " can't be the target of " + targeting + (restriction.opponentOnly() ? " opponents control" : "");
    }

    /** The quality of {@code source} that {@code restriction} names, or {@code null} when it covers every source. */
    private String qualityOf(GameData gameData, TargetingRestrictionEffect restriction, TargetSource source) {
        return switch (restriction.mode()) {
            case MONOCOLORED -> "monocolored";
            case MULTICOLORED -> "multicolored";
            case BLOCKED_COLORS, ALLOWED_COLORS_ONLY -> source.colors().stream()
                    .filter(restriction.colors()::contains).findFirst().map(TargetabilityService::nameOf).orElse(null);
            case ANY -> restriction.sourceCardTypes().stream()
                    .filter(type -> hasCardType(gameData, source, type)).findFirst()
                    .map(type -> restriction.hexproofLike() ? pluralOf(type) : type.getDisplayName().toLowerCase(Locale.ROOT))
                    .orElse(null);
        };
    }

    private static boolean isOpponent(UUID playerId, UUID otherPlayerId) {
        return playerId != null && otherPlayerId != null && !playerId.equals(otherPlayerId);
    }

    /**
     * Whether an effect lets {@code playerId} target {@code target} as though it didn't have hexproof (Detection Tower),
     * "hexproof from [quality]" included (CR 702.11e).
     */
    private boolean ignoresHexproofOf(GameData gameData, Permanent target, UUID playerId) {
        return ignoresHexproof(gameData, playerId, ignore -> switch (ignore.permanents()) {
            case PERMANENTS -> true;
            case CREATURES -> gameQueryService.isCreature(gameData, target);
        });
    }

    /**
     * Whether a matching {@link IgnoreOpponentHexproofEffect} is {@code playerId}'s: an active static ability of a
     * permanent they control (none an effect removed, CR 613.1f), or one floated on them.
     */
    private boolean ignoresHexproof(GameData gameData, UUID playerId, Predicate<IgnoreOpponentHexproofEffect> matches) {
        if (playerId == null) {
            return false;
        }
        return gameData.floatingPlayerEffects(playerId, IgnoreOpponentHexproofEffect.class).stream()
                .anyMatch(effect -> matches.test((IgnoreOpponentHexproofEffect) effect))
                || gameQueryService.activeStaticEffects(gameData, playerId, IgnoreOpponentHexproofEffect.class).stream()
                .anyMatch(active -> matches.test(active.effect()) && !gameData.removesOwnStaticAbility(
                        active.source().getId(), IgnoreOpponentHexproofEffect.class));
    }

    private static boolean canTargetOnlyWalls(TargetSource source) {
        ChooseOneEffect modal = modalOf(source.effects());
        if (modal == null && source.isSpell() && source.card() != null) {
            modal = modalOf(source.card().getSpellEffects());
        }
        return modal != null
                ? modal.options().stream().allMatch(mode -> canTargetOnlyWalls(mode.effects(),
                mode.targetFilters() == null || mode.targetFilters().isEmpty()
                        ? asList(mode.targetFilter()) : mode.targetFilters()))
                : canTargetOnlyWalls(source.effects(), source.filters());
    }

    private static ChooseOneEffect modalOf(List<CardEffect> effects) {
        return effects == null ? null : effects.stream().filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast).findFirst().orElse(null);
    }

    private static boolean canTargetOnlyWalls(List<CardEffect> effects, List<TargetFilter> filters) {
        if (filters != null && !filters.isEmpty()) {
            return filters.stream().allMatch(filter -> switch (filter) {
                case PermanentPredicateTargetFilter permanents -> admitsOnlyWalls(permanents.predicate());
                case ControlledPermanentPredicateTargetFilter permanents -> admitsOnlyWalls(permanents.predicate());
                case null, default -> false;
            });
        }
        return effects != null && !EffectResolution.allowsPlayerTargets(effects)
                && EffectResolution.declaredPermanentRestriction(effects)
                .map(TargetabilityService::admitsOnlyWalls).orElse(false);
    }

    private static boolean admitsOnlyWalls(PermanentPredicate predicate) {
        return switch (predicate) {
            case PermanentHasSubtypePredicate subtype -> subtype.subtype() == CardSubtype.WALL;
            case PermanentHasAnySubtypePredicate subtypes -> subtypes.subtypes().equals(Set.of(CardSubtype.WALL));
            case PermanentAllOfPredicate all -> all.predicates().stream().anyMatch(TargetabilityService::admitsOnlyWalls);
            case PermanentAnyOfPredicate any -> !any.predicates().isEmpty()
                    && any.predicates().stream().allMatch(TargetabilityService::admitsOnlyWalls);
            case null, default -> false;
        };
    }

    private static String nameOf(CardColor color) {
        return color.name().toLowerCase(Locale.ROOT);
    }

    private static String pluralOf(CardType type) {
        return type == CardType.SORCERY ? "sorceries" : type.getDisplayName().toLowerCase(Locale.ROOT) + "s";
    }
}
