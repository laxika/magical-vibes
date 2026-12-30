package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaSpendPermissions;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cost.ChosenCost;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A cast of the top card of a library through a permission to cast it from there. The card leaves as the cast begins.
 */
@Component
@RequiredArgsConstructor
class LibraryTopCastRules implements CastSourceRules<CastSource.LibraryTop, LibraryTopCastRules.Use> {

    private final GameQueryService gameQueryService;
    private final CastingPermissionService castingPermissionService;
    private final ManaSpendRules manaSpendRules;
    private final PermissionCosts permissionCosts;

    /**
     * How a spell cast from the top of a library through the hand's cast pipeline uses the permission that lets it be
     * cast from there: {@code libraryOwnerId}'s library, its free play ("without paying its mana cost"), the
     * normal-cost permission it uses ({@code null} for a free play, life paid rather than its mana cost, or the card's
     * own permission), and that permission's additional costs with the objects that pay them.
     */
    record Use(UUID libraryOwnerId, boolean freePlay, CastingPermissionService.TopLibraryCastPermission permission,
               List<ChosenCost> costs) implements SourceCastUse {
        Use {
            costs = List.copyOf(costs);
        }

        /** None for a cast that pays life or nothing instead of the mana cost. */
        @Override
        public boolean owesPermissionCosts() {
            return permission != null;
        }
    }

    @Override
    public Card card(GameData gameData, UUID casterId, CastSource.LibraryTop source) {
        List<Card> library = gameData.playerDecks.getOrDefault(source.libraryOwnerId(), List.of());
        return library.isEmpty() ? null : library.getFirst();
    }

    @Override
    public List<Card> takeOut(GameData gameData, UUID casterId, CastSource.LibraryTop source) {
        return null;
    }

    /**
     * Checks that {@code cast} may be made from the top of {@code source}'s library now, and says how it uses its
     * permission ({@link Use}): no effect stops spells being cast from libraries, a permission covers it for the
     * alternative cost the cast pays or its mana cost (CR 601.2b, 118.9a), and the spell-casting restrictions allow it.
     * A free play or life paid rather than its mana cost has X = 0 (CR 107.3b). A counter-removal cost whose counter
     * kinds aren't all chosen stops the cast to ask for the next one.
     */
    @Override
    public Use check(SourceCastCheck cast, CastSource.LibraryTop source) {
        GameData gameData = cast.gameData();
        UUID playerId = cast.playerId();
        Card face = cast.face();
        if (!gameQueryService.canPlayerCastSpellsFromZone(gameData, playerId, Zone.LIBRARY)) {
            throw new IllegalStateException("Spells can't be cast from libraries");
        }
        if (!gameQueryService.canCastSpellFromZone(gameData, face, Zone.LIBRARY, playerId)) {
            throw new IllegalStateException("Card can't be cast from the library");
        }
        cast.castLegality().run();
        boolean payingLife = cast.alternativeCost() != null
                && cast.alternativeCost().source() == HandAlternativeCost.Source.PERMISSION_LIFE;
        boolean freePlay = !cast.castingFaceDown() && cast.alternativeCost() == null
                && !gameData.castAnnouncesManaCost()
                && castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId, face);
        if (payingLife && !castingPermissionService.canCastFromTopOfLibraryByPayingLifeEqualToManaValue(
                gameData, playerId, face)) {
            throw new IllegalStateException("Top card is not castable from library");
        }
        if (payingLife
                && !gameQueryService.canPayLifeForCosts(gameData, playerId, gameData.manaValueOf(face))) {
            throw new IllegalStateException("Not enough life to cast the top card from the library");
        }
        if (!payingLife && !freePlay && !castingPermissionService.canCastFromTopOfLibraryNormally(
                gameData, playerId, face, cast.permissionXValue())) {
            throw new IllegalStateException("Top card is not castable from library");
        }
        if (payingLife || freePlay) {
            cast.requireNoX(null);
        }
        if (castingPermissionService.spendsManaAsThoughAnyColorFromLibraryTop(gameData, playerId, face)) {
            // Xanathar: "spend mana as though it were mana of any color", so not on {C} (CR 107.4c).
            manaSpendRules.allowForCast(gameData, playerId,
                    ManaSpendPermissions.of(AnyManaSpending.AS_THOUGH_ANY_COLOR));
        }
        if (payingLife || freePlay) {
            return new Use(source.libraryOwnerId(), freePlay, null, List.of());
        }
        CastingPermissionService.TopLibraryCastPermission permission = castingPermissionService
                .findTopLibraryCastPermission(gameData, playerId, face, cast.permissionXValue());
        return new Use(source.libraryOwnerId(), false, permission,
                permissionCosts.check(gameData, cast.player(), face, face, source, cast.xValue(), cast.request()));
    }

    @Override
    public List<HandAlternativeCost> alternativeCosts(GameData gameData, UUID casterId, CastSource.LibraryTop source,
                                                      Card card, int xValue) {
        List<HandAlternativeCost> costs = new ArrayList<>(
                gameQueryService.castGrants().handAlternativeCosts(gameData, casterId, card, xValue, Zone.LIBRARY));
        if (card != null && castingPermissionService.canCastFromTopOfLibraryByPayingLifeEqualToManaValue(gameData,
                casterId, card)) {
            costs.add(CastSources.lifePermission(gameData, card));
        }
        return costs;
    }

    @Override
    public boolean grantsFlash(GameData gameData, UUID casterId, CastSource.LibraryTop source, Card face) {
        return castingPermissionService.hasTopLibraryFlashGrant(gameData, casterId, face);
    }

    /**
     * Stamps {@code spell}, just put on the stack from the top of a library, with what that cast took from there: the
     * library is its zone of origin, its owner owns the spell (CR 108.3), the normal-cost permission it used is marked
     * used and gives its keywords and counters, and a permission to play the card for as long as it is on top ends.
     */
    @Override
    public void stamp(GameData gameData, UUID playerId, StackEntry spell, Card card, CastSource.LibraryTop source,
                      Use use) {
        spell.setSourceZone(Zone.LIBRARY);
        if (!playerId.equals(use.libraryOwnerId())) {
            spell.setOwnerIdOverride(use.libraryOwnerId());
        }
        if (use.permission() != null) {
            spell.grantKeywordsOnEntry(use.permission().grantedKeywords(), Duration.UNTIL_END_OF_TURN);
            if (gameQueryService.cardHasType(card, CardType.CREATURE, gameData)) {
                spell.addEnteringCounters(CounterType.PLUS_ONE_PLUS_ONE, use.permission().enterWithCounterCount());
            }
            castingPermissionService.markTopLibraryCastPermissionUsed(gameData, use.permission());
        }
        gameData.endLibraryTopPermission(use.libraryOwnerId());
    }

    /**
     * Whether the only permission that lets {@code playerId} cast {@code face} from the top of a library is one to pay
     * life equal to its mana value rather than its mana cost (Bolas's Citadel): no free-play permission and no
     * permission to pay its mana cost covers it.
     */
    boolean paysOnlyLife(GameData gameData, UUID playerId, Card face) {
        return castingPermissionService.canCastFromTopOfLibraryByPayingLifeEqualToManaValue(gameData, playerId, face)
                && !castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId, face)
                && !castingPermissionService.canCastFromTopOfLibraryNormally(gameData, playerId, face);
    }

    /**
     * The id of the permission a cast of {@code face} from the top of a library uses ({@link
     * CastingPermissionService#topLibraryCastPermissions}): the one its caster named, which must let it be cast, else
     * the default for the cost it names. {@code null} for a free play of that card and when none applies, which the
     * cast then refuses.
     */
    String permissionId(GameData gameData, UUID playerId, Card face, CastRequest request) {
        String namedId = gameData.announcedCastPermissionId;
        if (namedId != null) {
            if (castingPermissionService.topLibraryCastPermissions(gameData, playerId, face, null).stream()
                    .noneMatch(permission -> namedId.equals(permission.id()))) {
                throw new IllegalStateException("That permission doesn't let the card be cast from the library");
            }
            return namedId;
        }
        if (!request.castFaceDown() && gameData.announcedAlternativeCostId == null
                && castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId, face)) {
            return null;
        }
        boolean payingLife = HandAlternativeCost.Source.PERMISSION_LIFE.id()
                .equals(gameData.announcedAlternativeCostId);
        ManaCost manaCost = gameData.manaCostOf(face);
        String forChosenX = manaCost == null || !manaCost.hasX() ? null
                : castingPermissionService.defaultTopLibraryCastPermissionId(gameData, playerId, face, payingLife,
                request.xValue());
        return forChosenX != null ? forChosenX
                : castingPermissionService.defaultTopLibraryCastPermissionId(gameData, playerId, face, payingLife,
                null);
    }

    /**
     * The characteristics {@code physicalCard}, on top of a library, is played or cast with: its face-down ones, its
     * Adventure's (CR 716.3a), its prototype ones (CR 719.3a), its modal double-faced back face's when
     * {@code modeEncoding} selects it (CR 712.8c, 712.9) or its own.
     */
    static Card face(Card physicalCard, boolean castFaceDown, boolean adventure, boolean prototyped, int modeEncoding) {
        if (castFaceDown) {
            return CastingPermissionService.faceDownSpellCharacteristics(physicalCard);
        }
        if (adventure) {
            Card adventureFace = CastingPermissionService.adventureSpellCharacteristics(physicalCard);
            if (adventureFace == null) {
                throw new IllegalStateException("Card does not have a castable Adventure face");
            }
            return adventureFace;
        }
        if (prototyped) {
            return SpellCastingService.prototypedCharacteristics(physicalCard, false);
        }
        if (modeEncoding == 1) {
            Card backFace = CastingPermissionService.modalBackFaceSpellCharacteristics(physicalCard);
            if (backFace == null) {
                backFace = CastingPermissionService.modalBackLandCharacteristics(physicalCard);
            }
            if (backFace != null) {
                return backFace;
            }
        }
        return physicalCard;
    }
}
