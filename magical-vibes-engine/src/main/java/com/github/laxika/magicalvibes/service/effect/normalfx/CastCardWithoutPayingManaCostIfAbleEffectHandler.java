package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.IfNotCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardWithoutPayingManaCostIfAbleEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.FreeCastChecks;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import com.github.laxika.magicalvibes.service.spell.SplitCards;

/**
 * Resolves {@link CastCardWithoutPayingManaCostIfAbleEffect}: the card its subject names is cast by the player whose
 * zone it is in, during this resolution and without a "may" (CR 608.2g). An exiled card goes through the shared
 * exile free cast ({@link ExileFreeCastSupport}: Adventure and modal faces, split halves, targets, additional costs);
 * a card in a hand is cast through the cast session ({@link CastSessionService}), which asks its face, modes, kicker,
 * targets and cost increases (CR 601.2b-601.2g) and puts the card back in the hand if it isn't cast. A card that
 * can't be cast stays where it is. The step ends with any prompt it began, so it is a resolution's last step.
 */
@Component
@RequiredArgsConstructor
public class CastCardWithoutPayingManaCostIfAbleEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final ExileFreeCastSupport exileFreeCastSupport;
    private final GameLogService gameLogService;
    @Autowired
    @Lazy
    private CastSessionService castSessionService;
    @Autowired
    @Lazy
    private AdditionalSpellCostService additionalSpellCostService;
    private final SearchWindowCastSupport searchWindowCastSupport;
    @Autowired
    @Lazy
    private FreeCastChecks freeCastChecks;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CastCardWithoutPayingManaCostIfAbleEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var cast = (CastCardWithoutPayingManaCostIfAbleEffect) effect;
        List<SubjectResolutionService.LocatedCard> named =
                subjectResolutionService.locatedCards(gameData, entry, cast, cast.card());
        if (named.isEmpty()) {
            return;
        }
        SubjectResolutionService.LocatedCard located = named.getFirst();
        Card card = located.card();
        if (card.hasType(CardType.LAND)) {
            // A land is never a spell (CR 305.1), and one with another card type is played only as a land (CR 305.9).
            return;
        }
        Player caster = new Player(located.ownerId(), gameData.playerIdToName.get(located.ownerId()));
        if (located.zone() == Zone.EXILE) {
            ExiledCardEntry exiled = gameData.findExiledCard(card.getId());
            if (exiled == null || exiled.faceDown()) {
                return;
            }
            exileFreeCastSupport.castFromExileWithoutPaying(gameData, caster, card.getId(), false, false, false);
        } else if (located.zone() == Zone.LIBRARY) {
            castFromLibrary(gameData, caster, located);
        } else if (located.zone() == Zone.HAND) {
            castFromHand(gameData, caster, card);
        }
    }

    /**
     * Casts the card {@code located}, found in its caster's library, from there. One that can't be cast stays in the
     * library, and as nothing revealed it, the log doesn't name it.
     */
    private void castFromLibrary(GameData gameData, Player caster, SubjectResolutionService.LocatedCard located) {
        java.util.Set<SpellFace> faces = freeCastChecks.castableFaces(gameData, caster.getId(), located.card(),
                Zone.LIBRARY, 0, face -> true);
        if (faces.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(
                    "The card " + caster.getUsername() + " found can't be cast and stays in the library."));
            return;
        }
        searchWindowCastSupport.cast(gameData, caster, new SearchWindowCastSupport.Offer(located, faces), 0);
    }

    /**
     * Casts {@code card} from its caster's hand through the cast session (CR 608.2g), as any of its spell faces whose
     * additional costs can be paid (CR 712.8c, 716.3a), a split card's halves each judged alone (CR 709.3a), or both
     * halves fused (CR 702.102a), without paying its mana cost; a card that isn't cast stays in
     * the hand, as does a card with no face whose additional costs can be paid (CR 601.2h).
     */
    private void castThroughSession(GameData gameData, Player caster, Card card) {
        java.util.Set<SpellFace> faces = java.util.EnumSet.noneOf(SpellFace.class);
        for (SpellFace face : SpellFace.CASTABLE) {
            Card characteristics = CastAnnouncer.characteristics(card, face);
            if (characteristics != null && !characteristics.hasType(CardType.LAND)
                    && additionalSpellCostService.satisfiableWithoutManaCost(gameData, caster.getId(),
                    characteristics)) {
                faces.add(face);
            }
        }
        if (faces.isEmpty()) {
            gameLogService.append(gameData, GameLog.builder().card(card).text(SplitCards.isSplitCard(card)
                    ? " has no half that can be cast and stays in " + caster.getUsername() + "'s hand."
                    : " can't be cast and stays in " + caster.getUsername() + "'s hand.").build());
            return;
        }
        castSessionService.castFromHand(gameData, caster, caster.getId(), card.getId(),
                new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.notCastTo(
                        IfNotCast.HAND, caster.getId()), faces).forGeneric(0),
                true);
    }

    private void castFromHand(GameData gameData, Player caster, Card card) {
        UUID casterId = caster.getId();
        List<Card> hand = gameData.playerHands.get(casterId);
        int cardIndex = hand == null ? -1 : hand.indexOf(card);
        if (cardIndex < 0) {
            return;
        }
        castThroughSession(gameData, caster, card);
    }
}
