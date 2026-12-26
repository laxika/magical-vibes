package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardDrawingEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.service.ActingSeat;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Shared static utility methods for AI decision classes.
 */
public final class AiUtils {

    private AiUtils() {}

    /**
     * Whether the AI casts {@code card} from a hand or the command zone only as its front face, though the engine
     * would also let it use another: an Adventure or Omen, or the back face of a modal double-faced card whose faces
     * aren't modes of a {@link ChooseOneEffect}, through which the AI picks one. Such a card is castable for the AI
     * only when its front face is.
     */
    public static boolean castsFrontFaceOnly(Card card) {
        return card.hasInsetSpell() || card.isModalDoubleFaced()
                && card.getCastingCostsAndSpellEffects().stream()
                        .noneMatch(effect -> effect instanceof ChooseOneEffect modes && modes.chosenByCaster());
    }

    /**
     * Whether {@code playerId}, an AI, could cast {@code card} from {@code zoneOwnerId}'s {@code zone}, a hand or the
     * command zone, with {@code pool} paying for it and {@code extraCost} more generic mana, through a face the AI
     * casts ({@link #castsFrontFaceOnly}).
     */
    public static boolean isCastableFrom(GameActionAvailabilityService availability, GameData gameData, UUID playerId,
                                         Card card, Zone zone, UUID zoneOwnerId, ManaPool pool, int extraCost) {
        return castsFrontFaceOnly(card)
                ? availability.isFrontFaceCastableFrom(gameData, playerId, card, zone, zoneOwnerId, pool, extraCost)
                : availability.isCardPlayableFrom(gameData, playerId, card, zone, zoneOwnerId, pool, extraCost);
    }

    /** Who a card draw gives cards to, as the AI scores it ({@link #drawRecipients}). */
    public enum DrawRecipients {
        /** Only the drawing effect's controller: the AI's own card advantage. */
        CONTROLLER,
        /** Only the controller's opponents: a cost to the AI. */
        OPPONENTS,
        /** Every player alike: no card advantage for anyone. */
        EACH_PLAYER,
        /** A target player, chosen as the spell or ability goes on the stack. */
        TARGET_PLAYER,
        /** A player the event or the resolution names (the triggering, defending or a chosen player): not known ahead. */
        OTHER
    }

    /**
     * Who {@code draw} makes draw: the controller ({@code you()}, the source's controller), the opponents
     * ({@code eachOpponent()}, the opponents of you, the gift's opponent), every player ({@code eachPlayer()}), a
     * target player, or a player only the resolution knows. Only {@link DrawRecipients#CONTROLLER} is the AI's own card advantage.
     */
    public static DrawRecipients drawRecipients(CardDrawingEffect draw) {
        PlayerSubject player = draw.drawingPlayer();
        if (player instanceof PlayerSubject.You
                || player instanceof PlayerSubject.ControllerOf controller
                && controller.permanent() instanceof PermanentSubject.Source) {
            return DrawRecipients.CONTROLLER;
        }
        if (player instanceof PlayerSubject.Each each) {
            return each.relation() == PlayerSubject.Relation.OPPONENTS
                    ? DrawRecipients.OPPONENTS : DrawRecipients.EACH_PLAYER;
        }
        if (player instanceof PlayerSubject.OpponentsOf opponents && opponents.player() instanceof PlayerSubject.You
                || player instanceof PlayerSubject.GiftOpponent) {
            return DrawRecipients.OPPONENTS;
        }
        return player instanceof PlayerSubject.TargetPlayer ? DrawRecipients.TARGET_PLAYER : DrawRecipients.OTHER;
    }

    /** Whether {@code effect} is a card draw for its controller alone: the AI's own card advantage. */
    public static boolean drawsForController(CardEffect effect) {
        CardDrawingEffect draw = drawOf(effect);
        return draw != null && drawRecipients(draw) == DrawRecipients.CONTROLLER;
    }

    /**
     * {@code effect} without the "if" around it: the effect a {@link ConditionalEffect} wraps (through any number of
     * them), else {@code effect} itself. The AI reads a conditional draw or removal ("if one or more counters are moved
     * this way, draw a card", Black Panther; "exile target nonland permanent if its mana value is at most …", Prismatic
     * Ending) as the draw or the removal it may make.
     */
    public static CardEffect unconditional(CardEffect effect) {
        while (effect instanceof ConditionalEffect conditional) {
            effect = conditional.wrapped();
        }
        return effect;
    }

    /**
     * The draw {@code effect} makes, seen through a condition around it ({@link #unconditional}): the effect itself
     * when it is a draw, else the draw of a delayed ability about
     * nothing it creates ("draw a card at the beginning of the next turn's upkeep"), read as card advantage the way the
     * draw itself is; {@code null} when it makes none.
     */
    public static CardDrawingEffect drawOf(CardEffect effect) {
        effect = unconditional(effect);
        if (effect instanceof CardDrawingEffect draw) {
            return draw;
        }
        if (effect instanceof RegisterDelayedStepTriggerEffect delayed && delayed.about() == null
                && delayed.permanent() == null && delayed.card() == null && delayed.player() == null) {
            return delayed.effects().stream()
                    .filter(CardDrawingEffect.class::isInstance)
                    .map(CardDrawingEffect.class::cast)
                    .findFirst().orElse(null);
        }
        return null;
    }

    /**
     * {@code effects} with the effects of each delayed ability about the target they make ("this creature deals 2
     * damage to that creature at end of combat", Dwarven Sea Clan) after it: what will happen to the target, read as
     * what the ability does to it.
     */
    public static List<CardEffect> withEffectsDelayedAboutTheTarget(List<? extends CardEffect> effects) {
        List<CardEffect> all = new ArrayList<>();
        for (CardEffect effect : effects) {
            all.add(effect);
            if (effect instanceof RegisterDelayedStepTriggerEffect delayed && delayed.permanent() != null
                    && delayed.permanent().declaresTarget()) {
                all.addAll(delayed.effects());
            }
        }
        return all;
    }

    /**
     * {@code effects} with a draw for its controller after each delayed ability that puts into a hand the cards an
     * earlier step exiled from the top of the controller's own library ("exile the top card of your library face down.
     * Put that card into your hand at the beginning of your next end step", Necropotence): those cards are the
     * controller's card advantage, read as the draw of as many cards as the exile step exiles.
     */
    public static List<CardEffect> withDrawsDelayedFromOwnLibrary(List<? extends CardEffect> effects) {
        List<CardEffect> all = new ArrayList<>();
        ExileTopCardOfOwnLibraryEffect ownTopExile = null;
        for (CardEffect effect : effects) {
            all.add(effect);
            if (effect instanceof ExileTopCardOfOwnLibraryEffect exile) {
                ownTopExile = exile.player() instanceof PlayerSubject.You ? exile : null;
            } else if (ownTopExile != null && effect instanceof RegisterDelayedStepTriggerEffect delayed
                    && delayed.about() == StepKind.EXILE && delayed.effects().contains(
                            new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.EXILE)))) {
                all.add(new DrawCardEffect(ownTopExile.count()));
            }
        }
        return all;
    }

    /**
     * Whether the card's target filter contains a {@link PermanentManaValueEqualsXPredicate}, so
     * the announced X must equal the chosen target's mana value rather than being free to pick
     * (Entrancing Melody, Detonate). Every AI X chooser has to special-case these, including the
     * MCTS simulator's action enumeration, which is why this lives here rather than on one engine.
     */
    public static boolean hasManaValueEqualsXTarget(Card card) {
        TargetFilter filter = card.getTargetFilter();
        return filter instanceof PermanentPredicateTargetFilter pf
                && containsManaValueEqualsXPredicate(pf.predicate());
    }

    private static boolean containsManaValueEqualsXPredicate(PermanentPredicate predicate) {
        if (predicate instanceof PermanentManaValueEqualsXPredicate) {
            return true;
        }
        return predicate instanceof PermanentAllOfPredicate allOf
                && allOf.predicates().stream().anyMatch(AiUtils::containsManaValueEqualsXPredicate);
    }

    /**
     * Whether the card's target filter contains a {@link PermanentManaValueAtMostXPredicate}, so
     * the announced X must be at least the chosen target's mana value rather than being free to
     * pick.
     */
    public static boolean hasManaValueAtMostXTarget(Card card) {
        TargetFilter filter = card.getTargetFilter();
        return filter instanceof PermanentPredicateTargetFilter pf
                && containsManaValueAtMostXPredicate(pf.predicate());
    }

    private static boolean containsManaValueAtMostXPredicate(PermanentPredicate predicate) {
        if (predicate instanceof PermanentManaValueAtMostXPredicate) {
            return true;
        }
        return predicate instanceof PermanentAllOfPredicate allOf
                && allOf.predicates().stream().anyMatch(AiUtils::containsManaValueAtMostXPredicate);
    }

    /**
     * Minimum number of creatures that must be assigned together for the attacker to become
     * blocked: the engine's {@link GameQueryService#getMinBlockersRequired}.
     */
    static int minimumBlockersRequiredToBlock(GameData gameData, GameQueryService gameQueryService,
                                              Permanent attacker) {
        return gameQueryService.getMinBlockersRequired(gameData, attacker);
    }

    static UUID getOpponentId(GameData gameData, UUID playerId) {
        for (UUID id : gameData.orderedPlayerIds) {
            if (!id.equals(playerId)) {
                return id;
            }
        }
        return null;
    }

    /**
     * Whether an AI seated as {@code aiPlayerId} must answer a choice addressed to
     * {@code choicePlayerId}: whether it is that choice's {@link ActingSeat#decisionRecipient}.
     * Normally that is its own choices — but while it controls another player it answers that
     * player's too, and while another player controls it, none of its own: the controller makes
     * all of the controlled player's decisions (CR 724.5), and the engine takes the controller's
     * answer as the controlled player's ({@code ActingSeat}, in {@code GameService.act}).
     */
    static boolean isRespondingFor(GameData gameData, UUID aiPlayerId, UUID choicePlayerId) {
        return choicePlayerId != null
                && aiPlayerId.equals(ActingSeat.decisionRecipient(gameData, choicePlayerId));
    }

    /**
     * Whether blockers are declared and this combat still has damage to deal, so a combat trick can matter: in the
     * declare blockers step, after a first-strike damage step, or while combat damage waits on the stack. In the combat
     * damage step after the last damage was dealt it no longer can.
     */
    static boolean combatDamageStillToCome(GameData gameData) {
        return gameData.currentStep == TurnStep.DECLARE_BLOCKERS
                || gameData.currentStep == TurnStep.COMBAT_DAMAGE
                && (gameData.combatRecords.firstestStrikeStepComplete || gameData.combatRecords.firstStrikeStepComplete
                || gameData.pendingCombatDamageState != null);
    }
}
