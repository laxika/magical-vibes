package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.SplitCardCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExilePlayCostModifier;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Starts a cast of a copy that is currently in exile, optionally using a specified mana cost. The cast session makes
 * it ({@link #castCopyThroughSession}), its caster announcing face, modes, kicker, X and targets as the cast asks for
 * them; a copy with a cost the session doesn't ask stays on the legacy cast below, a split card's copy through
 * {@link SplitCardCastSupport}, so its half is chosen as it is cast.
 */
@Slf4j
@Component
public class ExileNormalCostCopySupport {

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastTargetSupport freeCastTargetSupport;

    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final InputCompletionService inputCompletionService;
    private final ExileCastTargetSupport exileCastTargetSupport;
    private final SpellCastingService spellCastingService;
    private final CastingCostService castingCostService;
    private final PotentialManaService potentialManaService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final SplitCardCastSupport splitCardCastSupport;
    private final ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;
    @Autowired
    @Lazy
    private CastSessionService castSessionService;

    public ExileNormalCostCopySupport(GameLogService gameLogService,
                                      @Lazy PlayerInputService playerInputService,
                                      @Lazy InputCompletionService inputCompletionService,
                                      ExileCastTargetSupport exileCastTargetSupport,
                                      @Lazy SpellCastingService spellCastingService,
                                      @Lazy CastingCostService castingCostService,
                                      @Lazy PotentialManaService potentialManaService,
                                      @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                                      @Lazy SplitCardCastSupport splitCardCastSupport,
                                      @Lazy ExileFreeCastQueueSupport exileFreeCastQueueSupport) {
        this.splitCardCastSupport = splitCardCastSupport;
        this.exileFreeCastQueueSupport = exileFreeCastQueueSupport;
        this.castingCostService = castingCostService;
        this.potentialManaService = potentialManaService;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.gameLogService = gameLogService;
        this.playerInputService = playerInputService;
        this.inputCompletionService = inputCompletionService;
        this.exileCastTargetSupport = exileCastTargetSupport;
        this.spellCastingService = spellCastingService;
    }

    public void offerCast(GameData gameData, Player player, Card copy) {
        offerCast(gameData, player, copy, null);
    }

    public void offerCast(GameData gameData, Player player, Card copy, String manaCostOverride) {
        offerCast(gameData, player, copy, manaCostOverride, null);
    }

    /**
     * Starts the cast of a copy. When the cost being paid contains {X} and {@code ability} is
     * supplied, the caster first announces X (CR 601.2b) through an X-value prompt that resumes in
     * {@link #resumeCastWithX}; otherwise X is 0.
     */
    public void offerCast(GameData gameData, Player player, Card copy, String manaCostOverride,
                          PendingMayAbility ability) {
        if (gameData.findExiledCard(copy.getId()) == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (castCopyThroughSession(gameData, player, copy, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST,
                manaCostOverride, " cannot be cast from exile.")) {
            return;
        }
        if (!exileFreeCastQueueSupport.castableFromExile(gameData, player.getId(), copy)) {
            gameData.removeFromExile(copy.getId());
            gameLogService.append(gameData, GameLog.cardThen(copy, " cannot be cast from exile."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (manaCostOverride != null) {
            gameData.setExilePlayCostModifier(copy.getId(), new ExilePlayCostModifier(player.getId(), null, 0, manaCostOverride));
        }

        if (SplitCardCastSupport.isSplitCard(copy)) {
            if (!splitCardCastSupport.beginFromExile(gameData, player.getId(), copy, true,
                    SplitCardCast.ExileCast.ofCopy(), Integer.MAX_VALUE, null, null)) {
                gameLogService.append(gameData, GameLog.cardThen(copy,
                        " has no half that can be cast and the copy ceases to exist."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            }
            return;
        }

        if (ability != null && beginXValueChoice(gameData, player, copy, manaCostOverride, ability)) {
            return;
        }
        continueCast(gameData, player, copy, 0);
    }

    /**
     * Casts {@code copy}, in exile, through the cast session while an effect resolves (CR 608.2g, 707.12), as each
     * nonland face it may be cast as from the zone it was created in (CR 712.8b, 716.3), for {@code price} instead of its
     * mana cost (CR 118.9; {@code "{0}"} for "without paying its mana cost", {@code null} for its own), with
     * {@code followUp}'s "if you do" riders once it is cast. A copy that can't be cast ceases to exist (CR 707.10a):
     * one with no face to cast now is logged with {@code cantCastReason}. Returns false, casting nothing, for a copy
     * the session doesn't cast ({@link SpellCastingService#sessionCasts}).
     */
    public boolean castCopyThroughSession(GameData gameData, Player player, Card copy,
                                          GameData.ResolutionCastFollowUp followUp, String price,
                                          String cantCastReason) {
        if (!SpellCastingService.sessionCasts(copy)) {
            return false;
        }
        Set<SpellFace> faces = CastAnnouncer.facesWhere(copy, face -> !face.hasType(CardType.LAND)
                && exileFreeCastQueueSupport.castableFromExile(gameData, player.getId(), face));
        if (faces.isEmpty()) {
            gameData.removeFromExile(copy.getId());
            gameLogService.append(gameData, GameLog.cardThen(copy, cantCastReason));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return true;
        }
        CastSource.ResolutionCast resolution = new CastSource.ResolutionCast(true, false, followUp, faces);
        castSessionService.castDuringResolution(gameData, player, copy.getId(),
                price == null ? resolution : resolution.forManaCost(price));
        return true;
    }

    /**
     * Opens the "choose a value for X" prompt for casting {@code copy} while paying a mana cost
     * that contains {X}. Returns false (and opens nothing) when the cost has no {X}. The cap comes
     * from potential mana so an untapped board still opens the prompt.
     */
    public boolean beginXValueChoice(GameData gameData, Player player, Card copy, String manaCostOverride,
                                     PendingMayAbility ability) {
        String costStr = manaCostOverride != null ? manaCostOverride : copy.getManaCost();
        if (costStr == null || costStr.isBlank()) {
            return false;
        }
        ManaCost cost = new ManaCost(costStr);
        if (!cost.hasX()) {
            return false;
        }
        int tax = castingCostService.getCastCostModifier(gameData, player.getId(), copy, 0,
                gameData.exileCastZone(copy.getId()));
        com.github.laxika.magicalvibes.model.ManaPool potential =
                potentialManaService.buildManaWindowPool(gameData, player.getId());
        int maxX = cost.calculateMaxX(potential, ManaSpendRules.contextFor(manaSpendRules, gameData, player.getId(),
                potential, new ManaPaidFor.Spell(copy)), tax);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.XValueChoice(
                player.getId(), 0, Math.max(0, maxX), "Choose a value for X to cast "
                + copy.getName() + ".", copy.getName(), true, costStr, ability));
        return true;
    }

    /** Resumes a normal-cost copy cast once the caster has announced X. */
    public void resumeCastWithX(GameData gameData, Player player, PendingMayAbility ability, int xValue) {
        Card copy = ability.sourceCard();
        if (gameData.findExiledCard(copy.getId()) == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        continueCast(gameData, player, copy, xValue);
    }

    private void continueCast(GameData gameData, Player player, Card copy, int xValue) {
        if (EffectResolution.needsTarget(copy)) {
            List<UUID> candidates = exileCastTargetSupport.firstSlotCandidates(
                    gameData, copy, player.getId());
            boolean legalTargets = copy.getMaxTargets() > 1
                    ? exileCastTargetSupport.hasLegalTargetSet(gameData, copy, player.getId())
                    : !candidates.isEmpty();
            if (!legalTargets) {
                gameData.removeFromExile(copy.getId());
                gameLogService.append(gameData, GameLog.cardThen(copy,
                        " has no valid targets and the copy ceases to exist."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }

            List<CardEffect> spellEffects = new ArrayList<>(copy.getCastingCostsAndSpellEffects());
            StackEntryType spellType = exileCastTargetSupport.mapCardTypeToSpellType(copy);
            freeCastTargetSupport.begin(gameData, player.getId(), new PermanentChoiceContext.ExileCastSpellTarget(
                    copy, player.getId(), spellEffects, spellType, true, List.of(), 0, false, 0, false, true,
                    null, null, xValue),
                    copy, spellEffects, xValue, false, candidates,
                    "Choose a target for " + copy.getName() + ".");
            return;
        }

        try {
            // A copy that stops to ask for its graveyard targets before paying ceases to exist if it can't be cast
            // once they are chosen (CR 601.2c, 601.2h, 707.10a).
            spellCastingService.playCardFromExileAsResolutionCast(gameData, player, copy.getId(), xValue, null,
                    List.of(), true, false, false, false, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST);
        } catch (IllegalStateException ex) {
            gameData.removeFromExile(copy.getId());
            log.info("Game {} - cast of copy {} could not be completed",
                    gameData.id, copy.getName());
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }
}
