package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.AlternativeCostKind;
import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.BestowCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardBeingCast;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastingOption;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.DisturbCast;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.HarmonizeCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaSpendPermissions;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardPermission;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.model.effect.ExileIfLeavesBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSourceActivatedAbilitiesUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityToCastSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeEqualToSpellManaValueCost;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBecomeCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cost.ChosenCost;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.PermanentTapPaymentSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PerpetuallyBecomeCreatureEffectHandler;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A cast from a graveyard through one of the permissions {@link GraveyardCastPermission} lists: the card's own ability
 * (flashback, disturb, escape, retrace...), a grant for the card or a permanent's or an effect's permission, each with
 * its cost and what comes with it. The card leaves the graveyard as the cast begins.
 */
@Component
@RequiredArgsConstructor
public class GraveyardCastRules implements CastSourceRules<CastSource.Graveyard, GraveyardCastRules.Use> {

    private final GameQueryService gameQueryService;
    private final CastingPermissionService castingPermissionService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ManaSpendRules manaSpendRules;
    private final CastCosts castCosts;
    private final PermissionCosts permissionCosts;
    private final PermanentTapPaymentSupport permanentTapPaymentSupport;
    private final PermanentRemovalService permanentRemovalService;
    private final TriggeredAbilityStackService triggeredAbilityStackService;

    /**
     * How a spell is cast from a graveyard: {@code card}, the card that left {@code ownerId}'s graveyard as the cast
     * began, through the permission of kind {@code kind}. It pays the alternative cost that permission names and
     * {@code costs}, what the permission costs beside mana with the objects that pay it. {@code harmonizeTaps} is the
     * creature harmonize taps, if any ({@link #payTaps}), {@code ownCast} the card's own graveyard cast (its own or a
     * granted mayhem) when it is cast through that and {@code slotType} the permanent type slot it uses (Muldrotha). A
     * sneak's spell enters attacking {@code sneakAttackTargetId}, what the returned creature attacked (CR 702.190a).
     */
    record Use(CastSource.Graveyard source, Card card, GraveyardCastPermission.Kind kind, List<ChosenCost> costs,
               List<UUID> harmonizeTaps, GraveyardCast ownCast, CardType slotType, UUID sneakAttackTargetId)
            implements SourceCastUse {
        Use {
            costs = List.copyOf(costs);
            harmonizeTaps = List.copyOf(harmonizeTaps);
        }

        /** One whose permission costs {@code costs} beside mana. */
        Use(CastSource.Graveyard source, Card card, GraveyardCastPermission.Kind kind,
                         List<ChosenCost> costs) {
            this(source, card, kind, costs, List.of(), null, null, null);
        }

        /** The filtered permission it uses ({@code source}'s grant), or {@code null} for another permission. */
        CastSpellsFromGraveyardPermission filteredPermission() {
            return kind == GraveyardCastPermission.Kind.FILTERED_PERMISSION
                    && source.grant() instanceof CastSpellsFromGraveyardPermission permission ? permission : null;
        }

        /** The owner of the graveyard the card was cast from. */
        UUID ownerId() {
            return source.ownerId();
        }

        /** The cards its permission's costs exile from its caster's graveyard. */
        List<Card> graveyardExiles() {
            return costs.stream().flatMap(chosen -> chosen.objects().graveyardCards().stream()).toList();
        }

        @Override
        public boolean costsIncludeX() {
            return costs.stream().anyMatch(chosen -> chosen.cost().paidWith().includesX());
        }

        @Override
        public boolean owesPermissionCosts() {
            return true;
        }

        /** Whether an effect's permission for this one card lets it be cast without paying its mana cost. */
        @Override
        public boolean freePlay() {
            return kind == GraveyardCastPermission.Kind.CARD_PERMISSION
                    && source.grant() instanceof GameData.GraveyardCardCastPermission grant
                    && grant.withoutPayingManaCost();
        }
    }

    /**
     * Where {@code card} in {@code ownerId}'s graveyard is cast from through {@code permission}, as {@code request}
     * says.
     */
    CastSource.Graveyard source(GameData gameData, UUID playerId, UUID ownerId, Card card,
                                GraveyardCastPermission permission, CastRequest request) {
        return castingPermissionService.graveyardCastSource(gameData, playerId, ownerId,
                permissionFace(gameData, card, request), permission).as(spellFace(card, request));
    }

    /**
     * The source {@code playerId}'s cast of the card at {@code graveyardCardIndex} of their graveyard, as
     * {@code request} announces it, would be cast from, with the permission it would use ({@link #permission});
     * {@code null} when no permission applies, several do and the cast names none, or a cast is already in progress.
     * What the costs of that permission are, and so the keys a cast names objects for them by, follows from it ({@link
     * CastCosts#permissionCosts}).
     */
    public CastSource.Graveyard graveyardCastSource(GameData gameData, UUID playerId, int graveyardCardIndex,
                                                    CastRequest request) {
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        if (graveyardCardIndex < 0 || graveyardCardIndex >= graveyard.size()) {
            return null;
        }
        Card card = graveyard.get(graveyardCardIndex);
        CastRequest graveyardRequest = adventureRequest(gameData, playerId, card, request);
        if (checkPermission(gameData, playerId, card, graveyardRequest).isPresent()) {
            return null;
        }
        GraveyardCastPermission permission = permission(gameData, playerId, card, graveyardRequest);
        return source(gameData, playerId, playerId, card, permission, graveyardRequest);
    }

    /**
     * {@code request}, a cast of {@code card} from a graveyard, cast as the card's Adventure (CR 716.3) when it says
     * so, when it names the permission that casts only the Adventure ({@link GraveyardCastPermission.Kind#ADVENTURE}),
     * or when it names no permission and a permission lets the Adventure be cast but none lets the card itself be: the
     * Adventure's characteristics alone are checked against the permission (CR 716.3a; Kess, Bösium Strip).
     */
    CastRequest adventureRequest(GameData gameData, UUID playerId, Card card, CastRequest request) {
        Card adventure = CastingPermissionService.adventureSpellCharacteristics(card);
        if (request.adventure() || request.castFaceDown() || adventure == null) {
            return request;
        }
        String announcedId = gameData.announcedCastPermissionId;
        boolean adventureCast = announcedId != null
                ? GraveyardCastPermission.Kind.ADVENTURE.id().equals(announcedId)
                : permissionsFor(gameData, playerId, card, SpellFace.CARD).isEmpty()
                && !permissionsFor(gameData, playerId, adventure, SpellFace.ADVENTURE).isEmpty();
        return adventureCast ? request.toBuilder().adventure(true).build() : request;
    }

    /**
     * What {@code card}, in a graveyard, is cast as by {@code request}: face down (CR 702.37c), its Adventure (CR
     * 716.3a), prototyped (CR 719.3a), a modal double-faced card's back face when X = 1 selects it (CR 712.8c), or
     * itself. An aftermath half is cast through the card's flashback, which the card itself has, so its permission is
     * the card's.
     */
    private static SpellFace spellFace(Card card, CastRequest request) {
        if (request.castFaceDown()) {
            return SpellFace.FACE_DOWN;
        }
        if (request.adventure()) {
            return SpellFace.ADVENTURE;
        }
        if (request.prototyped()) {
            return SpellFace.PROTOTYPED;
        }
        return request.xValue() == 1 && CastingPermissionService.modalBackFaceSpellCharacteristics(card) != null
                ? SpellFace.BACK_FACE : SpellFace.CARD;
    }

    /**
     * The characteristics {@code card}, in a graveyard, is cast with as {@code request} names them ({@link
     * #spellFace}); {@code null} when it has no such face.
     */
    static Card castFace(Card card, CastRequest request) {
        return CastAnnouncer.characteristics(card, spellFace(card, request));
    }

    /**
     * The characteristics the permission to cast {@code card} from a graveyard is judged with: those of the face
     * {@code request} names ({@link #castFace}), or, for a card with bestow cast for its bestow cost or, when the cast
     * names no cost, at a single target, those of the Aura spell it is cast bestowed as, which alone are evaluated (CR
     * 702.103d).
     */
    private Card permissionFace(GameData gameData, Card card, CastRequest request) {
        Card face = castFace(card, request);
        String announced = gameData.announcedAlternativeCostId;
        return face == card && (HandAlternativeCost.Source.BESTOW.id().equals(announced)
                || announced == null && request.targetId() != null && request.targetIds().isEmpty())
                && card.getCastingOption(BestowCast.class).isPresent()
                && !gameQueryService.graveyardCardsHaveLostAllAbilities(gameData)
                ? BestowCast.auraSpellCopy(card) : face;
    }

    /**
     * The permissions that let {@code playerId} cast {@code face}, a graveyard card's characteristics, from there: all
     * of them for its Adventure, and for any other face those that don't cast only the Adventure. A cast face down pays
     * {3} rather than the mana cost, so only a permission that has the mana cost paid lets it be made (CR 118.9a,
     * 702.37c).
     */
    private List<GraveyardCastPermission> permissionsFor(GameData gameData, UUID playerId, Card face,
                                                         SpellFace castAs) {
        return castingPermissionService.graveyardCastPermissions(gameData, playerId, face).stream()
                .filter(permission -> castAs == SpellFace.ADVENTURE
                        || permission.kind() != GraveyardCastPermission.Kind.ADVENTURE)
                .filter(permission -> castAs != SpellFace.FACE_DOWN || castingPermissionService
                        .graveyardPermissionPaysManaCost(gameData, playerId, face, permission))
                .toList();
    }

    /**
     * The graveyard cast permission {@code request}'s cast of {@code card} uses: the one it names, by its id or by its
     * kind's when only one of that kind applies ({@link GameData#announcedCastPermissionId}; a permanent type it
     * chooses for a slot names the permanent's "cast a permanent spell of each type" permission, Muldrotha's), else the
     * only one that applies. A cast that names none when several apply is refused before anything is paid, as the
     * player chooses which one they use and only one alternative cost can apply (CR 601.2b, 118.9a). A land isn't cast,
     * except face down: it is played ({@link LandPlayService}).
     */
    GraveyardCastPermission permission(GameData gameData, UUID playerId, Card card, CastRequest request) {
        GameActionException.throwIfPresent(checkPermission(gameData, playerId, card, request));
        return permissionsNamed(gameData, playerId, card, request).getFirst();
    }

    /**
     * The permissions to cast {@code card} from a graveyard as {@code request} casts it that the cast may mean: those
     * it names, or every one that applies when it names none.
     */
    private List<GraveyardCastPermission> permissionsNamed(GameData gameData, UUID playerId, Card card,
                                                           CastRequest request) {
        String namedId = request.chosenGraveyardType() != null ? GraveyardCastPermission.Kind.PERMANENT_CAST.id()
                : gameData.announcedCastPermissionId;
        return permissionsFor(gameData, playerId, permissionFace(gameData, card, request),
                spellFace(card, request)).stream()
                .filter(permission -> namedId == null || permission.isNamedBy(namedId))
                .toList();
    }

    /** Why {@link #permission} finds no one permission for {@code request}'s cast, or empty when it does. */
    private Optional<GameText> checkPermission(GameData gameData, UUID playerId, Card card, CastRequest request) {
        if (card.hasType(CardType.LAND) && !request.castFaceDown()) {
            return Optional.of(GameText.plain("Card cannot be cast from graveyard"));
        }
        if (request.castFaceDown() && request.adventure()) {
            return Optional.of(GameText.plain("A face-down spell can't be cast as an Adventure"));
        }
        if (gameData.castSource != null) {
            return Optional.of(GameText.plain("Already playing a card from another zone"));
        }
        Card face = permissionFace(gameData, card, request);
        if (face == null) {
            return Optional.of(GameText.plain(request.castFaceDown() ? "Card cannot be cast face down"
                    : request.prototyped() ? "Card can't be cast prototyped"
                    : "Card does not have a castable Adventure face"));
        }
        String namedId = gameData.announcedCastPermissionId;
        if (request.chosenGraveyardType() != null) {
            if (namedId != null && !namedId.equals(GraveyardCastPermission.Kind.PERMANENT_CAST.id())) {
                return Optional.of(GameText.plain("A permanent type is chosen only for a cast through a permission "
                        + "to cast a permanent spell of each type"));
            }
        } else if (namedId != null && GraveyardCastPermission.Kind.fromId(namedId).isEmpty()) {
            return Optional.of(GameText.plain("Unknown graveyard cast permission: " + namedId));
        }
        List<GraveyardCastPermission> permissions = permissionsNamed(gameData, playerId, card, request);
        if (permissions.isEmpty() && (namedId != null || request.chosenGraveyardType() != null)) {
            return Optional.of(GameText.plain("That permission doesn't let this card be cast from the graveyard"));
        }
        if (permissions.isEmpty()) {
            return Optional.of(GameText.plain(request.adventure()
                    ? "Card does not have permission to be cast as an Adventure"
                    : "Card cannot be cast from graveyard"));
        }
        if (permissions.size() > 1) {
            return Optional.of(GameText.plain("Name the permission to cast it from the graveyard with: "
                    + permissions.stream().map(GraveyardCastPermission::id).collect(Collectors.joining(", "))));
        }
        return Optional.empty();
    }

    /**
     * The id of the alternative cost a cast of {@code card} from {@code source} pays ({@link
     * GameData#announcedAlternativeCostId}): the one its permission has it pay, or, for a permission that pays the mana
     * cost, the one it names as {@code announcedId}; {@code null} for none.
     */
    String announcedCostId(GameData gameData, UUID playerId, Card card, CastSource.Graveyard source,
                           CastRequest request, String announcedId) {
        GraveyardCastPermission.Kind kind = source.permissionKind();
        String permissionCostId = request.castFaceDown() ? HandAlternativeCost.PRINTED_ID
                : permissionCostId(gameData, playerId, card, source);
        boolean namesAnotherCost = announcedId != null && !announcedId.equals(permissionCostId);
        if (namesAnotherCost && (permissionCostId != null || grantsEscape(source))) {
            // Only one alternative cost applies to a spell (CR 118.9a).
            throw new IllegalStateException("The graveyard casting permission requires a different alternative cost");
        }
        // A card with bestow cast at a single target through a permission that pays its mana cost is cast bestowed,
        // as the Aura spell (CR 702.103b).
        boolean bestowed = !namesAnotherCost && permissionCostId == null && !grantsEscape(source)
                && card.getCastingOption(BestowCast.class).isPresent() && request.targetId() != null
                && request.targetIds().isEmpty()
                && kind != GraveyardCastPermission.Kind.JUMP_START && kind != GraveyardCastPermission.Kind.RETRACE;
        return namesAnotherCost ? announcedId
                : bestowed ? HandAlternativeCost.Source.BESTOW.id() : permissionCostId;
    }

    /** The id of the alternative cost {@code source}'s permission has {@code card} cast for, or {@code null}. */
    private String permissionCostId(GameData gameData, UUID playerId, Card card, CastSource.Graveyard source) {
        GraveyardCastPermission.Kind kind = source.permissionKind();
        if (kind == GraveyardCastPermission.Kind.FILTERED_PERMISSION) {
            return filteredPermissionAlternativeCostId(source.grant());
        }
        if (paysFlashbackCost(kind)) {
            return HandAlternativeCost.Source.FLASHBACK.id();
        }
        if (kind == GraveyardCastPermission.Kind.DISTURB) {
            return HandAlternativeCost.Source.DISTURB.id();
        }
        if (isHarmonize(kind)) {
            return HandAlternativeCost.Source.HARMONIZE.id();
        }
        return kind == GraveyardCastPermission.Kind.GRAVEYARD_CAST && ownCastOption(gameData, playerId, card)
                .map(option -> ownCastManaCost(gameData, card, option)).isPresent()
                ? HandAlternativeCost.Source.GRAVEYARD_CAST.id() : null;
    }

    /**
     * Refuses, before anything moves, a cast of {@code card} from a graveyard through {@code permission} that can't be
     * made: a flashback an effect grants, or a harmonize, whose cost is the mana cost of a card that has none (CR
     * 118.6), and a disturb with no back face to cast or no mana in its cost (CR 702.146a). A payment for a cost the
     * permission doesn't have is refused with the cast's other keyed payments ({@link CastCosts#validate}).
     */
    void refuseUnpayable(GameData gameData, UUID playerId, Card card, GraveyardCastPermission permission) {
        GraveyardCastPermission.Kind kind = permission.kind();
        Optional<FlashbackCast> flashback = switch (kind) {
            case FLASHBACK -> card.effectiveFlashbackCast();
            case STATIC_FLASHBACK, GRANTED_FLASHBACK ->
                    Optional.ofNullable(permission.manaCost()).map(FlashbackCast::new);
            default -> Optional.empty();
        };
        if (paysFlashbackCost(kind) && flashback.isEmpty()
                || kind == GraveyardCastPermission.Kind.GRANTED_HARMONIZE && gameData.baseManaCostOf(card) == null) {
            throw new IllegalStateException("That cost is the mana cost of a card without one, so it can't be paid");
        }
        if (kind == GraveyardCastPermission.Kind.DISTURB && (card.getBackFaceCard() == null
                || card.getCastingOption(DisturbCast.class)
                .map(CastingOption::mana).isEmpty())) {
            throw new IllegalStateException("This card can't be cast transformed with disturb");
        }
    }

    /**
     * Whether the grant of the graveyard cast {@code source} casts the card with escape, an alternative cost even when
     * it is the card's mana cost (CR 702.138a): a filtered permission's or an effect's escape for the card.
     */
    private static boolean grantsEscape(CastSource.Graveyard source) {
        return source.grant() instanceof CastSpellsFromGraveyardPermission filtered && filtered.escape()
                || source.grant() instanceof GameData.GraveyardCardCastPermission cardGrant && cardGrant.escape();
    }

    /**
     * The id of the alternative cost a cast through the filtered graveyard permission {@code grant} pays rather than
     * the card's mana cost: the mana of the escape or sneak it grants ({@link
     * HandAlternativeCost.Source#GRAVEYARD_PERMISSION}, CR 702.138a, 702.190a) or life equal to the spell's mana value
     * ({@link HandAlternativeCost.Source#PERMISSION_LIFE}, Eye of Duskmantle); {@code null} when it pays the mana cost
     * (Underworld Breach's escape among them).
     */
    private static String filteredPermissionAlternativeCostId(CardEffect grant) {
        if (!(grant instanceof CastSpellsFromGraveyardPermission permission)) {
            return null;
        }
        if (permission.alternateManaCost() != null) {
            return HandAlternativeCost.Source.GRAVEYARD_PERMISSION.id();
        }
        return permission.alternateCost() instanceof PayLifeEqualToSpellManaValueCost
                ? HandAlternativeCost.Source.PERMISSION_LIFE.id() : null;
    }

    /** Whether a cast through a graveyard permission of kind {@code kind} pays a flashback cost (CR 702.34a). */
    private static boolean paysFlashbackCost(GraveyardCastPermission.Kind kind) {
        return kind == GraveyardCastPermission.Kind.FLASHBACK || kind == GraveyardCastPermission.Kind.STATIC_FLASHBACK
                || kind == GraveyardCastPermission.Kind.GRANTED_FLASHBACK;
    }

    /** Whether a cast through a graveyard permission of kind {@code kind} is a harmonize, printed or granted. */
    private static boolean isHarmonize(GraveyardCastPermission.Kind kind) {
        return kind == GraveyardCastPermission.Kind.HARMONIZE || kind == GraveyardCastPermission.Kind.GRANTED_HARMONIZE;
    }

    /**
     * {@code request}, a graveyard cast of {@code card} from {@code ownerId}'s graveyard, with the cards its delve
     * exiles from the caster's own graveyard (its {@link CostKey.Group#ADDITIONAL} part) counted as that graveyard is
     * once the card has left it (CR 601.2a), the card itself not one of them.
     */
    CastRequest afterLeaving(GameData gameData, UUID playerId, UUID ownerId, Card card, CastRequest request) {
        List<Card> graveyard = gameData.playerGraveyards.get(ownerId);
        int cardIndex = graveyard == null ? -1 : graveyard.indexOf(card);
        if (!playerId.equals(ownerId) || cardIndex < 0) {
            return request;
        }
        List<CostPayment> payments = request.costPayments();
        for (CastCosts.PayableCost part : castCosts.additionalCosts(gameData, playerId, card)) {
            CostPayment delve = part.cost() instanceof DelveCost ? CostPayment.find(payments, part.key()) : null;
            if (delve == null) {
                continue;
            }
            if (delve.graveyardCardIndices().contains(cardIndex)) {
                throw new IllegalStateException("The card being cast cannot be exiled for delve");
            }
            payments = CostPayment.with(payments, CostPayment.graveyardCards(part.key(), delve.graveyardCardIndices()
                    .stream().map(index -> index > cardIndex ? index - 1 : index).toList()));
        }
        return request.toBuilder().costPayments(payments).build();
    }

    UUID ownerOf(GameData gameData, List<Card> graveyard, UUID cardId) {
        UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
        if (ownerId != null) {
            return ownerId;
        }
        return gameData.playerGraveyards.entrySet().stream()
                .filter(entry -> entry.getValue() == graveyard
                        || entry.getValue() != null && entry.getValue().stream()
                        .anyMatch(card -> card.getId().equals(cardId)))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
    }

    /**
     * Whether a cast from {@code source} casts {@code card}'s aftermath half: it is cast from a graveyard through the
     * card's own flashback, which only that half has (CR 702.127a).
     */
    static boolean castsAftermathHalf(CastSource source, Card card) {
        return source instanceof CastSource.Graveyard graveyard
                && graveyard.permissionKind() == GraveyardCastPermission.Kind.FLASHBACK
                && card.graveyardCastHalf() != card;
    }

    @Override
    public Card card(GameData gameData, UUID casterId, CastSource.Graveyard source) {
        Card taken = taken(gameData, source);
        return taken != null ? taken
                : ResolutionCastRules.cardIn(gameData.playerGraveyards, source.ownerId(), source.cardId());
    }

    /** The card the cast in progress took out of the graveyard, or {@code null} when it took another. */
    private static Card taken(GameData gameData, CastSource.Graveyard source) {
        CardBeingCast taken = gameData.cardBeingCast;
        return taken != null && taken.is(Zone.GRAVEYARD, source.cardId()) ? taken.card() : null;
    }

    /** Checks the permission while the card is still in the graveyard, then takes it out. */
    @Override
    public List<Card> takeOut(GameData gameData, UUID casterId, CastSource.Graveyard source) {
        Card card = ResolutionCastRules.cardIn(gameData.playerGraveyards, source.ownerId(), source.cardId());
        if (card != null) {
            requirePermission(gameData, casterId, source, card);
            gameData.takeOutCardBeingCast(Zone.GRAVEYARD, source.ownerId(), card);
        }
        return CastSources.slotOf(card);
    }

    /**
     * Checks, while {@code card} is still in {@code source}'s graveyard, that its caster {@code playerId} may cast it
     * from there through the permission {@code source} names (CR 601.3): spells can be cast from graveyards, this card
     * can, and the permission still lets it be cast, judged for a bestowed cast with the Aura spell's characteristics
     * alone (CR 702.103d), and for a face-down one with its face-down characteristics (CR 702.37c).
     */
    private void requirePermission(GameData gameData, UUID playerId, CastSource.Graveyard source, Card card) {
        if (!gameQueryService.canPlayerCastSpellsFromZone(gameData, playerId, Zone.GRAVEYARD)) {
            throw new IllegalStateException("Spells can't be cast from graveyards");
        }
        Card face = source.face() != SpellFace.CARD ? CastAnnouncer.characteristics(card, source.face())
                : HandAlternativeCost.Source.BESTOW.id().equals(gameData.announcedAlternativeCostId)
                && card.getCastingOption(BestowCast.class).isPresent() ? BestowCast.auraSpellCopy(card) : card;
        if (face == null || !gameQueryService.canCastSpellFromZone(gameData, face, Zone.GRAVEYARD, playerId)) {
            throw new IllegalStateException("Card can't be cast from the graveyard");
        }
        if (castingPermissionService.graveyardCastPermissions(gameData, playerId, face).stream()
                .noneMatch(permission -> permission.isNamedBy(source.permissionId()))) {
            throw new IllegalStateException("That permission doesn't let this card be cast from the graveyard");
        }
    }

    /**
     * Checks that {@code cast} may be made from {@code source} now: the card left the graveyard as the cast began (its
     * permission was checked then, {@link #requirePermission}), and the spell-casting restrictions and the spell's
     * timing allow it (CR 702.34a: flashback changes only where the card is cast from).
     */
    @Override
    public Use check(SourceCastCheck cast, CastSource.Graveyard source) {
        GameData gameData = cast.gameData();
        UUID playerId = cast.playerId();
        Player player = cast.player();
        CastRequest request = cast.request();
        Card card = taken(gameData, source);
        if (card == null) {
            throw new IllegalStateException("Card is not in the graveyard");
        }
        Card face = cast.ofChosenHalf().face();
        cast.castLegality().run();
        GraveyardCastPermission.Kind kind = source.permissionKind();
        if (kind == null) {
            throw new IllegalStateException("Unknown graveyard cast permission");
        }
        if (isHarmonize(kind)) {
            // Up to one untapped creature its caster controls, chosen as the harmonize cost is (CR 702.180b).
            List<UUID> tapIds = CastCosts.objectsFor(castCosts.permissionCosts(gameData, playerId, face, source),
                    request.costPayments(), CastCosts.HarmonizeTap.class).permanents();
            if (!PermissionCosts.stillAsked(request)) {
                validateHarmonizeTapCost(gameData, player, tapIds);
            }
            return new Use(source, card, kind, List.of(), tapIds, null, null, null);
        }
        if (kind == GraveyardCastPermission.Kind.PERMANENT_CAST) {
            return new Use(source, card, kind, List.of(), List.of(), null,
                    permanentTypeSlot(gameData, source, face, request.chosenGraveyardType()), null);
        }
        if (kind == GraveyardCastPermission.Kind.FILTERED_PERMISSION) {
            return checkFilteredPermissionCosts(gameData, player, source, card, face, cast.xValue(), request);
        }
        GraveyardCast ownCast = kind == GraveyardCastPermission.Kind.GRAVEYARD_CAST
                ? ownCastOption(gameData, playerId, card)
                .orElseThrow(() -> new IllegalStateException("Card cannot be cast from graveyard")) : null;
        if (manaSpending(source).isAny()) {
            // Mana is spendable on the spell as the grant lets it be (CR 118.14).
            manaSpendRules.allowForCast(gameData, playerId,
                    ManaSpendPermissions.of(AnyManaSpending.AS_THOUGH_ANY_COLOR));
        }
        return new Use(source, card, kind,
                permissionCosts.check(gameData, player, card, face, source, cast.xValue(), request), List.of(),
                ownCast, null, null);
    }

    /**
     * Checks, before anything is paid (CR 601.2h), what a cast of {@code card} as {@code face} with X {@code xValue}
     * through the filtered graveyard permission {@code source} grants (Lurrus, Kess, Underworld Breach, Ninja Teen)
     * takes: the spell with its announced X still matches the permission's filter, as its mana value on the stack
     * counts X (CR 202.3e; Lurrus's ruling); life equal to its mana value paid rather than its mana cost can be paid
     * and leaves X 0 (CR 107.3b); the permission's additional costs are payable with the objects {@code request} names
     * (each keyed to its part, {@link CastCosts#permissionCosts}); its escape exiles the named number of other cards
     * from its caster's graveyard (CR 702.138a); and a sneak returns an unblocked attacker whose attack the spell joins
     * (CR 702.190a).
     */
    private Use checkFilteredPermissionCosts(GameData gameData, Player player, CastSource.Graveyard source, Card card,
                                             Card face, int xValue, CastRequest request) {
        UUID playerId = player.getId();
        if (!(source.grant() instanceof CastSpellsFromGraveyardPermission permission)) {
            throw new IllegalStateException("Card cannot be cast from graveyard");
        }
        ManaCost manaCost = gameData.manaCostOf(face);
        boolean hasX = manaCost != null && manaCost.hasX();
        boolean payingLife = permission.alternateCost() instanceof PayLifeEqualToSpellManaValueCost;
        if (payingLife && hasX && xValue != 0) {
            throw new IllegalStateException("X must be 0 when paying life instead of the mana cost");
        }
        if (payingLife
                && !gameQueryService.canPayLifeForCosts(gameData, playerId, gameData.manaValueOf(face))) {
            throw new IllegalStateException("Cannot pay life alternative cost");
        }
        if (hasX && xValue > 0) {
            Card spellWithAnnouncedX = face.createRuntimeCopy();
            spellWithAnnouncedX.setManaCost(gameData.baseManaCostOf(face).replace("{X}", "{" + xValue + "}"));
            Permanent granting = source.grantSourceId() == null ? null
                    : gameQueryService.findPermanentById(gameData, source.grantSourceId());
            if (!predicateEvaluationService.matchesCardPredicate(spellWithAnnouncedX, permission.filter(),
                    granting == null ? null : granting.getOriginalCard().getId(), gameData,
                    source.ownerId() == null ? playerId : source.ownerId(),
                    granting == null ? null : granting.getId(), null)) {
                throw new IllegalStateException(
                        "The announced X makes the spell ineligible for this graveyard permission");
            }
        }
        List<ChosenCost> costs = permissionCosts.check(gameData, player, card, face, source, xValue, request);
        if (PermissionCosts.stillAsked(request)) {
            return new Use(source, card, GraveyardCastPermission.Kind.FILTERED_PERMISSION, costs);
        }
        UUID sneakAttackTargetId = null;
        if (permission.sneak()) {
            sneakAttackTargetId = findSneakAttackTargetId(gameData, costs.stream()
                    .filter(chosen -> chosen.cost() instanceof ReturnPermanentToHandCost)
                    .flatMap(chosen -> chosen.objects().permanentIds().stream()).findFirst().orElse(null));
            if (sneakAttackTargetId == null) {
                throw new IllegalStateException("Sneak requires an attacking creature with a legal attack target");
            }
        }
        return new Use(source, card, GraveyardCastPermission.Kind.FILTERED_PERMISSION, costs, List.of(),
                null, null, sneakAttackTargetId);
    }

    /**
     * How the grant of the graveyard cast {@code source} lets mana be spent on the spell: of any type for an effect's
     * permission that says so, as its play permission says for the turn's play permission (CR 118.14).
     */
    private static AnyManaSpending manaSpending(CastSource.Graveyard source) {
        if (source.grant() instanceof GameData.GraveyardCardCastPermission grant) {
            return grant.anyManaType() ? AnyManaSpending.ANY_TYPE : AnyManaSpending.NONE;
        }
        return source.grant() instanceof GameData.GraveyardCastFilterPermission grant ? grant.manaSpending()
                : AnyManaSpending.NONE;
    }

    @Override
    public AnyManaSpending manaSpending(GameData gameData, UUID casterId, CastSource.Graveyard source, Card face) {
        return manaSpending(source);
    }

    /**
     * None for a cast through another permission than the card's own graveyard cast, as a cost increase that comes with
     * that permission ("if you pay {1} more", Risen Executioner) doesn't apply then.
     */
    @Override
    public Zone costChangeZone(CastSource.Graveyard source, Card card) {
        return source.permissionKind() != GraveyardCastPermission.Kind.GRAVEYARD_CAST
                && card.getCastingOption(GraveyardCast.class).isPresent() ? null : Zone.GRAVEYARD;
    }

    /**
     * The permanent type of {@code card} whose slot a cast through a permanent's "cast a permanent spell of each
     * permanent type from your graveyard" ({@code source}'s grant source, Muldrotha) uses this turn: {@code chosen}, a
     * nonland permanent type of the card whose slot is still unused, else the first such type the card has.
     */
    private CardType permanentTypeSlot(GameData gameData, CastSource.Graveyard source, Card card, CardType chosen) {
        Set<CardType> used = gameData.turnRecords.permanentTypesCastFromGraveyard
                .getOrDefault(source.grantSourceId(), Set.of());
        if (chosen != null) {
            if (!gameQueryService.cardHasType(card, chosen, gameData) || !chosen.isPermanentType()
                    || chosen == CardType.LAND
                    || used.contains(chosen)) {
                throw new IllegalStateException("Invalid chosen graveyard type: " + chosen);
            }
            return chosen;
        }
        return Stream.concat(Stream.of(card.getType()), gameQueryService.getCardTypes(card, gameData, null).stream())
                .filter(type -> type != null && type.isPermanentType() && type != CardType.LAND
                        && !used.contains(type))
                .findFirst().orElse(null);
    }

    /**
     * The costs the card may be cast for by itself or a permanent's grant, then the one {@code source}'s permission has
     * it cast for. A face-down cast, whose permission was judged by its face-down characteristics, pays the card's own
     * {3} (CR 702.37c).
     */
    @Override
    public List<HandAlternativeCost> alternativeCosts(GameData gameData, UUID casterId, CastSource.Graveyard source,
                                                      Card card, int xValue) {
        List<HandAlternativeCost> costs = new ArrayList<>(source.face() != SpellFace.FACE_DOWN
                ? gameQueryService.castGrants().graveyardAlternativeCosts(gameData, casterId, card, xValue)
                : gameQueryService.castGrants().handAlternativeCosts(gameData, casterId, card, xValue, Zone.GRAVEYARD));
        if (card == null) {
            return costs;
        }
        CastSpellsFromGraveyardPermission filtered =
                source.grant() instanceof CastSpellsFromGraveyardPermission permission ? permission : null;
        if (filtered != null && filtered.alternateCost() instanceof PayLifeEqualToSpellManaValueCost) {
            costs.add(CastSources.lifePermission(gameData, card));
        }
        flashbackManaCost(gameData, source, card, xValue).ifPresent(manaCost ->
                costs.add(HandAlternativeCost.exileMana(HandAlternativeCost.Source.FLASHBACK, manaCost)));
        disturbManaCost(gameData, source).ifPresent(manaCost ->
                costs.add(HandAlternativeCost.exileMana(HandAlternativeCost.Source.DISTURB, manaCost)));
        harmonizeManaCost(gameData, source).ifPresent(manaCost ->
                costs.add(HandAlternativeCost.exileMana(HandAlternativeCost.Source.HARMONIZE, manaCost)));
        ownCastManaCost(gameData, casterId, source).ifPresent(manaCost ->
                costs.add(HandAlternativeCost.exileMana(HandAlternativeCost.Source.GRAVEYARD_CAST, manaCost)));
        if (filtered != null && filtered.alternateManaCost() != null) {
            costs.add(HandAlternativeCost.exileMana(HandAlternativeCost.Source.GRAVEYARD_PERMISSION,
                    filtered.alternateManaCost()));
        }
        return costs;
    }

    /**
     * The mana flashback cost of the card cast from a graveyard through {@code source}'s permission (CR 702.34a): the
     * card's own ({0} for one whose cost has no mana, Dread Return's), or the granted one the permission names, which
     * for a flashback at the card's mana cost is that of {@code card} as {@code xValue} chooses its split half (CR
     * 709.3a); empty for a permission that isn't a flashback.
     */
    private Optional<String> flashbackManaCost(GameData gameData, CastSource.Graveyard source, Card card, int xValue) {
        return switch (source.permissionKind()) {
            case FLASHBACK -> Optional.ofNullable(taken(gameData, source)).orElse(card)
                    .effectiveFlashbackCast()
                    .map(flashback -> flashback.mana() == null ? "{0}" : flashback.manaCostString());
            case STATIC_FLASHBACK, GRANTED_FLASHBACK -> Optional.ofNullable(
                    castingPermissionService.grantedFlashbackManaCost(gameData, source.permissionId(),
                            SpellCastingService.selectedSplitModeCharacteristics(card, xValue)));
            case null, default -> Optional.empty();
        };
    }

    /**
     * The disturb cost of the card cast from a graveyard through {@code source}'s permission when that permission is
     * its disturb (CR 702.146a); else empty.
     */
    private static Optional<String> disturbManaCost(GameData gameData, CastSource.Graveyard source) {
        Card graveyardCard = taken(gameData, source);
        if (graveyardCard == null
                || source.permissionKind() != GraveyardCastPermission.Kind.DISTURB) {
            return Optional.empty();
        }
        return graveyardCard.getCastingOption(DisturbCast.class)
                .map(CastingOption::manaCostString);
    }

    /**
     * The harmonize cost of the card cast from a graveyard through {@code source}'s permission when that permission is
     * a harmonize (CR 702.180a): its printed harmonize's own, or its mana cost for the harmonize an effect granted it
     * (Songcrafter Mage), the two being distinct abilities the cast names between; else empty.
     */
    private static Optional<String> harmonizeManaCost(GameData gameData, CastSource.Graveyard source) {
        Card graveyardCard = taken(gameData, source);
        if (graveyardCard == null) {
            return Optional.empty();
        }
        if (source.permissionKind() == GraveyardCastPermission.Kind.GRANTED_HARMONIZE) {
            return Optional.ofNullable(gameData.baseManaCostOf(graveyardCard));
        }
        if (source.permissionKind() != GraveyardCastPermission.Kind.HARMONIZE) {
            return Optional.empty();
        }
        return graveyardCard.getCastingOption(HarmonizeCast.class)
                .map(CastingOption::manaCostString);
    }

    /**
     * The mana cost {@code playerId} pays rather than the mana cost of the card cast from a graveyard through
     * {@code source}'s permission, when that permission is the card's own graveyard cast (escape, mayhem, a blitz or
     * warp from a graveyard, {@link #ownCastManaCost}) and it has one; else empty.
     */
    private Optional<String> ownCastManaCost(GameData gameData, UUID playerId, CastSource.Graveyard source) {
        Card graveyardCard = taken(gameData, source);
        if (graveyardCard == null
                || source.permissionKind() != GraveyardCastPermission.Kind.GRAVEYARD_CAST) {
            return Optional.empty();
        }
        return ownCastOption(gameData, playerId, graveyardCard)
                .map(option -> ownCastManaCost(gameData, graveyardCard, option));
    }

    /**
     * The graveyard cast {@code card} has of its own for {@code playerId}: its printed one (escape, mayhem, "you may
     * cast this card from your graveyard"), else the mayhem a permanent of theirs grants it (Green Goblin).
     */
    private Optional<GraveyardCast> ownCastOption(GameData gameData, UUID playerId, Card card) {
        return card.getCastingOption(GraveyardCast.class)
                .or(() -> castingPermissionService.findMayhemCastOption(gameData, playerId, card));
    }

    /**
     * The mana cost {@code card}'s own graveyard cast {@code option} has {@code playerId} pay rather than its mana cost
     * (CR 118.9): the option's own (escape, mayhem, a blitz or warp from a graveyard), or for a mayhem a permanent
     * grants the card, the card's mana cost, as that mayhem cost is equal to it (Green Goblin); {@code null} when the
     * option pays the mana cost itself.
     */
    private static String ownCastManaCost(GameData gameData, Card card, GraveyardCast option) {
        if (option.alternateManaCost() != null) {
            return option.alternateManaCost();
        }
        return card.getCastingOption(GraveyardCast.class).isEmpty() ? gameData.baseManaCostOf(card) : null;
    }

    private void validateHarmonizeTapCost(GameData gameData, Player player, List<UUID> tapPermanentIds) {
        List<UUID> selectedIds = tapPermanentIds == null ? List.of() : tapPermanentIds;
        if (selectedIds.size() > 1) {
            throw new IllegalStateException("Harmonize can tap at most one creature");
        }
        if (selectedIds.isEmpty()) {
            return;
        }
        UUID permanentId = selectedIds.getFirst();
        Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
        if (permanent == null
                || !player.getId().equals(gameQueryService.findPermanentController(gameData, permanentId))) {
            throw new IllegalStateException("Harmonize creature is not on your battlefield");
        }
        if (!gameQueryService.isCreature(gameData, permanent) || permanent.isTapped()) {
            throw new IllegalStateException("Harmonize requires an untapped creature you control");
        }
        if (gameQueryService.cantBeChosen(gameData, permanent)) {
            throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, permanent), " can't be chosen"));
        }
    }

    /** The power of the creature harmonize taps, as the total cost is determined (CR 702.180a, 601.2f). */
    @Override
    public int costReduction(GameData gameData, Use use) {
        return isHarmonize(use.kind()) ? harmonizeTapPower(gameData, use.harmonizeTaps()) : 0;
    }

    private int harmonizeTapPower(GameData gameData, List<UUID> tapPermanentIds) {
        if (tapPermanentIds == null || tapPermanentIds.isEmpty()) {
            return 0;
        }
        Permanent permanent = gameQueryService.findPermanentById(gameData, tapPermanentIds.getFirst());
        return Math.max(0, gameQueryService.getEffectivePower(gameData, permanent));
    }

    /** Taps harmonize's creature (CR 701.26a). */
    @Override
    public void payTaps(CostContext context, Use use) {
        if (!use.harmonizeTaps().isEmpty()) {
            permanentTapPaymentSupport.tap(context,
                    permanentTapPaymentSupport.permanents(context.gameData(), use.harmonizeTaps()), " for ");
        }
    }

    private UUID findSneakAttackTargetId(GameData gameData, UUID returnedPermanentId) {
        if (returnedPermanentId == null) {
            return null;
        }
        Permanent returnedPermanent = gameQueryService.findPermanentById(gameData, returnedPermanentId);
        return returnedPermanent == null ? null : returnedPermanent.getAttackTarget();
    }

    /**
     * Completes the move of {@code use}'s card from its graveyard to the stack as {@code spell}, just put there: the
     * card is a new object (CR 400.7), its zone of origin and owner (CR 108.3) are stamped, and a spell cast with
     * flashback or jump-start is exiled instead of going anywhere else when it leaves the stack (CR 702.34a, 702.133a);
     * one cast with retrace isn't (CR 702.81a). One cast with disturb is marked so, its back face being exiled instead
     * of going to a graveyard as its own text says.
     */
    @Override
    public void stamp(GameData gameData, UUID playerId, StackEntry spell, Card card, CastSource.Graveyard source,
                      Use use) {
        gameData.forgetCardBeingCast();
        stampPermissionUse(gameData, playerId, spell, use);
        permanentRemovalService.completeGraveyardDeparture(gameData, use.ownerId(), use.card());
        if (spell.getPhysicalCard() == null) {
            spell.setPhysicalCard(use.card());
        }
        spell.setSourceZone(Zone.GRAVEYARD);
        if (!playerId.equals(use.ownerId())) {
            spell.setOwnerIdOverride(use.ownerId());
        }
        if (use.kind() == GraveyardCastPermission.Kind.DISTURB) {
            spell.setCastWithDisturb(true);
        } else if (use.kind() == GraveyardCastPermission.Kind.GRAVEYARD_CAST) {
            stampOwnCast(gameData, spell, use);
        } else {
            spell.setCastWithFlashback(paysFlashbackCost(use.kind())
                    || use.kind() == GraveyardCastPermission.Kind.JUMP_START
                    || isHarmonize(use.kind()));
        }
    }

    /**
     * Uses up, as the cast of {@code spell} from a graveyard completes, the permission it used ({@code use}), and
     * stamps the spell with that permission's riders; a cast that stops or fails before this uses nothing (CR 601.2i,
     * 734.1). An effect's permission for this one card ends, may exile the spell instead of putting it into a
     * graveyard, and may have its source gain the card's activated abilities; the turn's "you may play [cards] from
     * your graveyard" permission puts its counters and subtype on a permanent spell, exiles an instant or sorcery spell
     * instead of putting it into a graveyard and has a permanent enter tapped as it says, and a single-use one ends;
     * Muldrotha's permission uses the slot of the permanent type the spell was cast as; one cast through Bösium Strip's
     * permission is exiled instead of being put into a graveyard. These read the card's grants before it stops being
     * the object in the graveyard (CR 400.7).
     */
    private void stampPermissionUse(GameData gameData, UUID playerId, StackEntry spell, Use use) {
        Card card = use.card();
        boolean permanentSpell = card.getType() != null && card.getType().isPermanentType()
                && card.getType() != CardType.LAND;
        switch (use.kind()) {
            case CARD_PERMISSION -> {
                // Its source's "when you cast it" ability triggers once the spell has become cast (CR 601.2i).
                int stackBeforeRiders = gameData.stack.size();
                GameData.GraveyardCardCastPermission permission = consumeCardPermission(gameData,
                        playerId, card, use.source().grant() instanceof GameData.GraveyardCardCastPermission grant
                                ? grant : null, gameData.graveyardCardCastGrants(card.getId()));
                SpellCastingService.deferSpellCastCostTriggers(gameData, stackBeforeRiders);
                if (permission != null && permission.exileInsteadOfGraveyard()) {
                    spell.setExileInsteadOfGraveyard(true);
                }
                if (use.source().grant() instanceof GameData.GraveyardCardCastPermission grant && grant.escape()) {
                    spell.setCastWithEscape(true);
                }
            }
            case TOP_OF_GRAVEYARD -> spell.setExileInsteadOfGraveyard(true);
            case PLAY_PERMISSION -> {
                if (use.source().grant() instanceof GameData.GraveyardCastFilterPermission permission) {
                    if (permanentSpell && permission.singleUse()) {
                        if (permission.entryCounterType() != null) {
                            spell.addEnteringCounters(permission.entryCounterType(), 1);
                        }
                        if (permission.grantedSubtype() != null) {
                            spell.getGrantedSubtypesOnEntry().add(permission.grantedSubtype());
                        }
                    }
                    if (permanentSpell && permission.enterWithCounter() != null
                            && permission.enterWithCounterCount() > 0) {
                        spell.setEnteringCounterCount(permission.enterWithCounter(),
                                permission.enterWithCounterCount());
                    }
                    if (!permanentSpell && permission.exileInsteadOfGraveyard()) {
                        spell.setExileInsteadOfGraveyard(true);
                    }
                    castingPermissionService.consumeGraveyardCastFilterPermission(gameData, permission);
                }
                if (permanentSpell && gameData.graveyardPlayEntersTapped(card.getId())) {
                    spell.setEntersTapped(true);
                }
            }
            case FILTERED_PERMISSION -> stampFilteredPermissionUse(gameData, playerId, spell, use);
            case PERMANENT_CAST -> {
                if (use.source().grantSourceId() != null && use.slotType() != null) {
                    gameData.turnRecords.permanentTypesCastFromGraveyard
                            .computeIfAbsent(use.source().grantSourceId(), ignored -> ConcurrentHashMap.newKeySet())
                            .add(use.slotType());
                }
            }
            default -> {
            }
        }
    }

    /**
     * Uses up, as the cast of {@code spell} completes, the filtered permission {@code use} cast it through (a
     * once-each-turn permission of a permanent or plane is spent for the turn, CR 601.2i), and stamps the spell with
     * that permission's riders: cast with escape (CR 702.138c) or sneak, entering tapped and attacking what the
     * returned creature attacked (CR 702.190a), for an alternative cost; a permanent spell entering tapped or with
     * counters, gaining the permission's triggered ability or "exile it if it would leave the battlefield" (or
     * perpetually becoming a creature, Mischievous Lookout); an instant or sorcery exiled instead of being put into a
     * graveyard (Kess).
     */
    private void stampFilteredPermissionUse(GameData gameData, UUID playerId, StackEntry spell, Use use) {
        CastSpellsFromGraveyardPermission permission = use.filteredPermission();
        if (permission == null) {
            return;
        }
        if (use.source().grantSourceId() != null) {
            castingPermissionService.markFilteredGraveyardPermissionUsed(gameData, playerId,
                    use.source().grantSourceId());
        }
        Card spellCard = spell.getCard();
        boolean permanentSpell = spellCard.getType() != null && spellCard.getType().isPermanentType()
                && spellCard.getType() != CardType.LAND;
        if (permission.escape()) {
            spell.setCastWithEscape(true);
        }
        if (permission.alternateManaCost() != null || permission.alternateCost() != null) {
            spell.setAlternateCost(true);
        }
        if (permission.sneak()) {
            spell.setSneak(true);
            spell.setEntersTapped(true);
            spell.setAttackedTargetId(use.sneakAttackTargetId());
        }
        if (!permanentSpell) {
            if (permission.exileAfterResolution()) {
                spell.setExileInsteadOfGraveyard(true);
            }
            return;
        }
        if (permission.entersTapped()) {
            spell.setEntersTapped(true);
        }
        if (permission.enterWithCounter() != null) {
            spell.setEnteringCounterCount(permission.enterWithCounter(), permission.enterWithCounterCount());
        }
        GrantTriggeredAbilityToCastSpellEffect grant = permission.entryTriggeredAbilityGrant();
        if (grant != null && grant.grantedEffect() instanceof PerpetuallyBecomeCreatureEffect become) {
            // The change is made as the spell is cast, so it stays with the card if the spell is countered.
            PerpetuallyBecomeCreatureEffectHandler.become(gameData, use.card().getId(), become.power(),
                    become.toughness(), become.subtype());
        } else if (grant != null) {
            spell.addPersistentAbilityOnEntry(grant.grantedAbility());
        }
        if (permission.exileIfLeavesBattlefield()) {
            spell.addPersistentAbilityOnEntry(ExileIfLeavesBattlefieldEffect.ability());
        }
    }

    /**
     * Stamps {@code spell}, cast from a graveyard through its card's own graveyard cast ({@code use}), with what that
     * cast is: mutating (CR 702.140a); escaped, with the cards its escape cost exiled (CR 702.138b); exiled rather than
     * put anywhere else when the option says so; a blitz when it pays the card's blitz cost (CR 702.152a); with warp
     * when the card has it (CR 702.185a).
     */
    private static void stampOwnCast(GameData gameData, StackEntry spell, Use use) {
        GraveyardCast option = use.ownCast();
        spell.setCastWithEscape(option.escape());
        spell.setCastWithMutate(option.mutate());
        spell.setEscapeExiledCardIds(use.graveyardExiles().stream().map(Card::getId).toList());
        if (option.exileAfterResolution()) {
            spell.setExileInsteadOfGraveyard(true);
        }
        String alternativeManaCost = ownCastManaCost(gameData, use.card(), option);
        if (alternativeManaCost != null) {
            spell.setAlternativeCost(alternativeCostKind(use.card(), alternativeManaCost));
        }
        spell.setCastWithWarp(use.card().hasKeyword(Keyword.WARP));
    }

    /**
     * The alternative cost a graveyard cast for {@code alternateManaCost} is. "You may cast this card from your
     * graveyard using its blitz ability" (Sabin, Master Monk; Tenacious Underdog) is written as a graveyard cast for
     * the blitz mana cost, so that cast pays the blitz cost (CR 702.152a); any other is some other alternative cost.
     */
    private static AlternativeCostKind alternativeCostKind(Card card, String alternateManaCost) {
        boolean blitz = card.getCastingOption(AlternateHandCast.class)
                .filter(AlternateHandCast::blitz)
                .map(CastingOption::manaCostString)
                .filter(alternateManaCost::equals)
                .isPresent();
        return blitz ? AlternativeCostKind.BLITZ : AlternativeCostKind.OTHER;
    }

    /**
     * Consumes the one-shot graveyard cast permission the card was cast with and applies its rider: Havengul Lich
     * queues the "gains all activated abilities of that card" trigger. Returns the consumed permission, or {@code null}
     * if the card was not cast via such a permission.
     */
    private GameData.GraveyardCardCastPermission consumeCardPermission(
            GameData gameData, UUID playerId, Card castCard,
            GameData.GraveyardCardCastPermission capturedPermission,
            List<GameData.GraveyardCardCastPermission> capturedGrants) {
        GameData.GraveyardCardCastPermission permission = capturedPermission;
        gameData.endFloatingEffectsOnCard(castCard.getId(), Zone.GRAVEYARD);
        List<GameData.GraveyardCardCastPermission> riders = new ArrayList<>();
        for (GameData.GraveyardCardCastPermission grant : capturedGrants) {
            if (grant.copySourceActivatedAbilities() && playerId.equals(grant.castingPlayerId())) {
                riders.add(grant);
            }
        }
        if (riders.isEmpty() && permission != null && permission.copySourceActivatedAbilities()) {
            riders.add(permission);
        }

        for (GameData.GraveyardCardCastPermission rider : riders) {
            UUID sourcePermanentId = rider.sourcePermanentId();
            Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
            Card sourceCard = source != null ? source.getCard() : castCard;
            // "When you cast it this turn, this creature gains all activated abilities of that card until end of turn"
            // (Havengul Lich): a delayed triggered ability with the Lich as its source (CR 603.7e).
            triggeredAbilityStackService.putDelayed(gameData, TriggeredAbilityStackService.madeAbility(sourceCard,
                    playerId, sourceCard.getName() + "'s ability",
                    List.of(new GrantSourceActivatedAbilitiesUntilEndOfTurnEffect(
                            new ArrayList<>(castCard.getActivatedAbilities(Zone.BATTLEFIELD)),
                            castCard.getName())),
                    0, sourcePermanentId));
        }
        return permission;
    }
}
