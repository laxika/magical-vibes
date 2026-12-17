package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.SplitCardCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.ExilePlayCostModifier;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CopyImprintedCardAndMayCastCopyEffect;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileCastTargetSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostAnnouncementSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileNormalCostCopySupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.SplitCardCastSupport;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Accept/decline half of {@link CopyImprintedCardAndMayCastCopyEffect}. A declined copy is removed from the exile zone
 * it was parked in, since a copy of a card outside the stack or battlefield ceases to exist (CR 707.10a). Both paths
 * ask {@link ExileFreeCastQueueSupport#castableFromExile} first, so a copy keeps its own "cast this spell only during
 * ..." restriction and a casting prohibition stops it (CR 601.3). An accepted
 * copy of an imprinted card is cast for free through the free-cast queue; a copy of a card a card subject named is cast
 * as part of the resolution through the cast session ({@link ExileNormalCostCopySupport#castCopyThroughSession}), a
 * copy with a cost the session doesn't ask by the legacy cast below, with the effect's cast options (split halves, a modal spell's mode, a modal double-faced
 * card's face and X when its costs are paid, an alternative mana cost paid instead of its own, the life loss and the "if you do" rider after the cast).
 */
@Component
@RequiredArgsConstructor
public class CopyImprintedCardAndMayCastCopyHandler implements MayEffectHandlerBean {

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastTargetSupport freeCastTargetSupport;

    private final GameLogService gameLogService;
    private final ExileCastTargetSupport exileCastTargetSupport;
    private final LifeSupport lifeSupport;
    private final InputCompletionService inputCompletionService;
    private final PlayerInputService playerInputService;
    private final SpellCastingService spellCastingService;
    private final ExileNormalCostCopySupport exileNormalCostCopySupport;
    private final CastCosts castCosts;
    @Autowired
    @Lazy
    private SplitCardCastSupport splitCardCastSupport;
    @Autowired
    @Lazy
    private InteractionHandlerRegistry interactionHandlerRegistry;
    @Autowired
    @Lazy
    private ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @Autowired
    @Lazy
    private FreeCastCostAnnouncementSupport freeCastCostAnnouncementSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CopyImprintedCardAndMayCastCopyEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        Card copy = ability.sourceCard();
        CopyImprintedCardAndMayCastCopyEffect effect = copyEffect(ability);

        if (!accepted) {
            gameData.removeFromExile(copy.getId());
            gameLogService.append(gameData,
                    GameLog.textCardText(player.getUsername() + " declines to cast the copy of ", copy, "."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (effect.cards() == null) {
            exileFreeCastQueueSupport.queueCopiesForFreeCast(gameData, player.getId(), List.of(copy.getId()));
            return;
        }

        ExiledCardEntry exiledEntry = gameData.findExiledCard(copy.getId());
        if (exiledEntry == null || copy.hasType(CardType.LAND)) {
            gameData.removeFromExile(copy.getId());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        // The copy is cast as part of the resolution through the cast session, "if you do" following its cast.
        String price = effect.alternativeManaCost() != null ? effect.alternativeManaCost()
                : effect.withoutPayingManaCost() ? "{0}" : null;
        if (exileNormalCostCopySupport.castCopyThroughSession(gameData, player, copy,
                GameData.ResolutionCastFollowUp.afterCast(effect.afterSuccessfulCastEffect(),
                        ability.sourcePermanentId(), effect.lifeLossOnCast()),
                price, " can't be cast and ceases to exist.")) {
            return;
        }
        if (!effect.withoutPayingManaCost() && copy.isModalDoubleFaced() && copy.getBackFaceCard() != null
                && !copy.getBackFaceCard().hasType(CardType.LAND)) {
            // The caster of a copy of a modal double-faced card chooses the face it is cast as (CR 712.8b).
            Map<String, Boolean> faces = new LinkedHashMap<>();
            faces.put("Cast " + copy.getName(), false);
            faces.put("Cast " + copy.getBackFaceCard().getName(), true);
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    player.getId(), null, null, new ChoiceContext.ExileCopyCastFaceChoice(ability, faces),
                    new ArrayList<>(faces.keySet()), "Choose which spell to cast."));
            return;
        }
        castAcceptedCopy(gameData, player, ability, effect);
    }

    /**
     * Casts the copy as the face its caster chose ({@link ChoiceContext.ExileCopyCastFaceChoice}): cast as its back
     * face, the copy has only that face's characteristics, and only they are evaluated as it is cast (CR 712.8c).
     */
    public void completeFaceChoice(GameData gameData, Player player, String choice,
                                   ChoiceContext.ExileCopyCastFaceChoice context) {
        Boolean backFace = context.faces().get(choice);
        if (backFace == null) throw new IllegalStateException("Invalid spell face choice");
        gameData.interaction.clearAwaitingInput();
        PendingMayAbility ability = context.ability();
        Card copy = ability.sourceCard();
        if (gameData.findExiledCard(copy.getId()) == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (backFace) {
            Card face = copy.createRuntimeCopyWithFace(copy.getBackFaceCard());
            face.setBackFaceCard(null);
            face.setModalDoubleFaced(false);
            face.freeze();
            for (int i = 0; i < gameData.exiledCards.size(); i++) {
                ExiledCardEntry entry = gameData.exiledCards.get(i);
                if (entry.card().getId().equals(copy.getId())) {
                    gameData.exiledCards.set(i, entry.withCard(face));
                    break;
                }
            }
            ability = ability.withSourceCard(face);
        }
        castAcceptedCopy(gameData, player, ability, copyEffect(ability));
    }

    private void castAcceptedCopy(GameData gameData, Player player, PendingMayAbility ability,
                                  CopyImprintedCardAndMayCastCopyEffect effect) {
        Card copy = ability.sourceCard();
        if (!exileFreeCastQueueSupport.castableFromExile(gameData, player.getId(), copy)) {
            // Judged in the zone the copy was created in (a graveyard's casting prohibition stops a graveyard copy).
            gameData.removeFromExile(copy.getId());
            gameLogService.append(gameData, GameLog.cardThen(copy, " can't be cast and ceases to exist."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (effect.alternativeManaCost() != null) {
            // "By paying {N} rather than paying its mana cost": the alternative cost replaces its mana cost (CR 118.9).
            gameData.setExilePlayCostModifier(copy.getId(),
                    new ExilePlayCostModifier(player.getId(), null, 0, effect.alternativeManaCost()));
        }
        if (SplitCardCastSupport.isSplitCard(copy)) {
            if (!splitCardCastSupport.beginFromExile(gameData, player.getId(), copy,
                    !effect.withoutPayingManaCost(),
                    SplitCardCast.ExileCast.ofCopy().losingLifeOnCast(effect.lifeLossOnCast()), Integer.MAX_VALUE,
                    effect.afterSuccessfulCastEffect(), ability.sourcePermanentId())) {
                gameLogService.append(gameData, GameLog.cardThen(copy,
                        " has no half that can be cast and the copy ceases to exist."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            }
            return;
        }
        if (effect.withoutPayingManaCost() && effect.alternativeManaCost() == null
                && ExileFreeCastSupport.castsModalBackFaceWithoutMode(copy)) {
            // The caster chooses the face a copy of a modal double-faced card is cast as (CR 712.8b): the free-cast
            // queue offers both.
            queueWithRider(gameData, player, ability, effect, copy);
            return;
        }
        if (effect.withoutPayingManaCost()) {
            gameData.setExilePlayWithoutPayingManaCost(copy.getId(), true);
            ChooseOneEffect modal = singleChoiceModal(copy);
            if (modal != null) {
                Map<String, Integer> modes = new LinkedHashMap<>();
                for (int mode = 0; mode < modal.options().size(); mode++) {
                    if (modal.options().get(mode).handOnly()) continue;
                    modes.put(modal.options().get(mode).label(), mode);
                }
                // CR 601.2b: a modal spell's mode is chosen as it is cast, before it can be responded to.
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        player.getId(), null, null,
                        new ChoiceContext.ExileCopyCastModeChoice(ability, modes),
                        new ArrayList<>(modes.keySet()), "Choose a mode for " + copy.getName() + "."));
                return;
            }
        } else if (exileNormalCostCopySupport.beginXValueChoice(gameData, player, copy,
                effect.alternativeManaCost(), ability)) {
            return;
        }

        castCopy(gameData, player, ability, effect, 0);
    }

    /** Casts the copy with the mode the caster chose for it. */
    public void completeModeChoice(GameData gameData, Player player, String choice,
                                   ChoiceContext.ExileCopyCastModeChoice context) {
        Integer mode = context.modes().get(choice);
        if (mode == null) throw new IllegalStateException("Invalid mode choice");
        gameData.interaction.clearAwaitingInput();
        PendingMayAbility ability = context.ability();
        CopyImprintedCardAndMayCastCopyEffect effect = copyEffect(ability);
        if (gameData.findExiledCard(ability.sourceCard().getId()) == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        castCopy(gameData, player, ability, effect, mode);
    }

    private static CopyImprintedCardAndMayCastCopyEffect copyEffect(PendingMayAbility ability) {
        return ability.effects().stream()
                .filter(CopyImprintedCardAndMayCastCopyEffect.class::isInstance)
                .map(CopyImprintedCardAndMayCastCopyEffect.class::cast)
                .findFirst()
                .orElseThrow();
    }

    private static ChooseOneEffect singleChoiceModal(Card card) {
        return card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal).map(ChooseOneEffect.class::cast)
                .filter(modal -> modal.choicesRequired() == 1 && !modal.modesMayRepeat())
                .findFirst().orElse(null);
    }

    /** Resumes the copy cast once the caster has announced X for the cost being paid. */
    public void resumeCastWithX(GameData gameData, Player player, PendingMayAbility ability, int xValue) {
        Card copy = ability.sourceCard();
        CopyImprintedCardAndMayCastCopyEffect effect = copyEffect(ability);
        if (gameData.findExiledCard(copy.getId()) == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        castCopy(gameData, player, ability, effect, xValue);
    }

    /**
     * Goes on with a copy cast {@link #castCopy} paused to announce its kicker or the way it pays an "[A] or [B]"
     * additional cost (CR 601.2b).
     */
    public void resumeAfterAnnouncement(GameData gameData, Player player,
                                        PayFreeCastCostIncreaseEffect.CopyCast cast) {
        PendingMayAbility ability = cast.ability();
        if (gameData.findExiledCard(ability.sourceCard().getId()) == null) {
            FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, ability.sourceCard().getId());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        castCopy(gameData, player, ability, copyEffect(ability), cast.xValue());
    }

    private void castCopy(GameData gameData, Player player, PendingMayAbility ability,
                          CopyImprintedCardAndMayCastCopyEffect effect, int xValue) {
        Card copy = ability.sourceCard();
        StackEntryType spellType = exileCastTargetSupport.mapCardTypeToSpellType(copy);
        List<CardEffect> spellEffects = new ArrayList<>(copy.getCastingCostsAndSpellEffects());
        boolean targeted = EffectResolution.needsTarget(copy) || EffectResolution.needsSpellTarget(spellEffects);
        List<UUID> firstCandidates = targeted
                ? exileCastTargetSupport.firstSlotCandidates(gameData, copy, player.getId()) : List.of();
        boolean hasLegalTargets = !targeted || (copy.getMaxTargets() > 1
                ? exileCastTargetSupport.hasLegalTargetSet(gameData, copy, player.getId())
                : !firstCandidates.isEmpty());
        // A free cast announces its kicker and the way it pays an "[A] or [B]" additional cost before its targets
        // (CR 601.2b); each answer casts the copy again. A copy that announced either, or whose own additional costs
        // take objects the cast below names none of (queuePaysOwnCosts), is cast by the free-cast queue, which asks
        // for them, pays them and keeps its kicker, its targets chosen as the queue casts it (CR 601.2h); what
        // follows its cast is done once the queue has cast it (GameData#freeCastCopyRiders, CR 608.2c).
        boolean announces = effect.withoutPayingManaCost() && hasLegalTargets;
        if (announces) {
            if (freeCastCostAnnouncementSupport.asksBeforeTargets(gameData, player.getId(), copy, copy.getId(),
                    Zone.EXILE, new PayFreeCastCostIncreaseEffect.CopyCast(ability, xValue))) {
                return;
            }
            if (gameData.freeCastKickedIds.contains(copy.getId())
                    || gameData.freeCastAnnouncedCostWays.containsKey(copy.getId())
                    || queuePaysOwnCosts(gameData, player.getId(), copy, targeted)) {
                queueWithRider(gameData, player, ability, effect, copy);
                return;
            }
            spellEffects = new ArrayList<>(freeCastCostAnnouncementSupport.announcedEffects(gameData, player.getId(),
                    copy, copy.getId(), spellEffects));
        }
        if (targeted) {
            if (!hasLegalTargets) {
                gameData.removeFromExile(copy.getId());
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }

            freeCastTargetSupport.begin(gameData, player.getId(), new PermanentChoiceContext.ExileCastSpellTarget(
                    copy, player.getId(), spellEffects, spellType, true, List.of(), 0, true,
                    effect.lifeLossOnCast(), false, false, effect.afterSuccessfulCastEffect(),
                    ability.sourcePermanentId(), xValue),
                    copy, spellEffects, xValue, gameData.freeCastKickedIds.contains(copy.getId()), firstCandidates,
                    "Choose a target for " + copy.getName() + ".");
            return;
        }

        try {
            // A copy that stops to ask for its graveyard targets is followed by the riders once it is cast.
            if (spellCastingService.playCardFromExileAsResolutionCast(gameData, player, copy.getId(), xValue, null,
                    List.of(), true, false, false, false, GameData.ResolutionCastFollowUp.afterCast(
                            effect.afterSuccessfulCastEffect(), ability.sourcePermanentId(),
                            effect.lifeLossOnCast()))) {
                exileCastTargetSupport.resolveAfterSuccessfulCast(gameData, copy, player.getId(),
                        ability.sourcePermanentId(), effect.afterSuccessfulCastEffect());
                applyLifeLoss(gameData, player, copy, effect.lifeLossOnCast());
            }
        } catch (IllegalStateException ex) {
            gameData.removeFromExile(copy.getId());
            gameLogService.append(gameData, GameLog.cardThen(copy,
                    " can't be cast and ceases to exist."));
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Whether the free-cast queue must cast {@code copy} to pay its own additional costs: a cast without paying its
     * mana cost still pays them (CR 118.9d, 601.2h), and the cast from exile this handler makes names no object for
     * them. So the queue, which asks for the objects, casts a copy with an "[A] or [B]" cost whose ways take objects
     * (its caster chooses the way, even when only one can be paid) or with a mandatory cost taking a fixed number of
     * objects, unless the cast from exile stops to ask for it itself (a lone sacrifice, behold, or an untargeted
     * spell's lone discard, {@link SpellCastingService#asksForUnnamedSourceCastCost}). Costs a cast may pay with no
     * object (optional ones, "any number", casualty) are left to the cast from exile, which pays none.
     */
    private boolean queuePaysOwnCosts(GameData gameData, UUID playerId, Card copy, boolean targeted) {
        if (FreeCastCostAnnouncementSupport.hasObjectCostWays(copy)) {
            return true;
        }
        boolean discards = copy.getCastingCosts().stream().anyMatch(DiscardCardTypeCost.class::isInstance);
        if (SpellCastingService.asksForUnnamedSourceCastCost(copy) && !(discards && targeted)) {
            return false;
        }
        return castCosts.additionalCosts(gameData, playerId, copy).stream()
                .anyMatch(part -> part.count() > 0 && part.cost() instanceof CostEffect cost
                        && copy.getCastingCosts().contains(cost) && !mayBePaidWithNoObject(cost));
    }

    private static boolean mayBePaidWithNoObject(CostEffect cost) {
        return cost instanceof SacrificePermanentCost sacrifice && sacrifice.optional()
                || cost instanceof PutCounterOnControlledCreatureCost putCounter && putCounter.optional()
                || cost instanceof CasualtyCost;
    }

    /**
     * Hands the copy to the free-cast queue, which pays its additional costs, with what follows its cast
     * ("if you do, you lose N life"; "if you do, [effect]"), done once the queue has cast it (CR 608.2c).
     */
    private void queueWithRider(GameData gameData, Player player, PendingMayAbility ability,
                                CopyImprintedCardAndMayCastCopyEffect effect, Card copy) {
        if (effect.lifeLossOnCast() > 0 || effect.afterSuccessfulCastEffect() != null) {
            gameData.freeCastCopyRiders.put(copy.getId(), new GameData.CopyCastRider(player.getId(), copy,
                    effect.lifeLossOnCast(), effect.afterSuccessfulCastEffect(), ability.sourcePermanentId(), false));
        }
        exileFreeCastQueueSupport.queueCopiesForFreeCast(gameData, player.getId(), List.of(copy.getId()));
    }

    /**
     * "If you do, you lose N life": the loss follows the cast (CR 608.2c). It is a step of its own of the parked
     * resolution that offered the cast, so a Lich's Duel Mastery sacrifice replacing it has its death replacements
     * chosen before any life is lost (CR 616.1).
     */
    public void applyLifeLoss(GameData gameData, Player player, Card copy, int amount) {
        lifeSupport.loseLifeAsStepOfParkedResolution(gameData, Map.of(player.getId(), amount), copy.getName());
    }
}
