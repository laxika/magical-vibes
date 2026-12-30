package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Objects;

/**
 * "At the beginning of [step], [effects]" made after an earlier step of the same resolution and about what that step
 * did ("exile those tokens", "return those cards to their owners' hands"): a delayed triggered ability that triggers
 * the next time its step begins (CR 603.7b). Its effects name those objects as a later step of the resolution would:
 * {@code Subjects.cardsThisWay(EXILE)}, {@code AmountThisWay.stillExiled()}, {@code Subjects.createdThisResolution()}.
 * "Sacrifice it at the beginning of the next end step" after "put it onto the battlefield" is
 * {@link #aboutPutOntoBattlefield}: "it" is the permanent the card became, the ability's triggering permanent when it
 * is one. An object that left its zone since is a new object and isn't affected (CR 603.7c, 400.7). An ability that does
 * nothing but act on those objects is not created when there are none, as it could affect nothing; one that does more
 * ("return those cards to your hand, then draw a card") always is ({@code alsoIfNothingHappened}, CR 603.7a). One about
 * no earlier step ("discard three cards at the beginning of the next end step") is {@link #atNext}. One about a card in
 * a graveyard ("return that card to the battlefield at the beginning of the next end step") is {@link #aboutCardAtNext}.
 *
 * @param about            the step it is about: the most recent one of that kind ({@link StepKind#EXILE},
 *                         {@link StepKind#SEEK}, {@link StepKind#CONJURE}: those cards; {@link StepKind#RETURN}: the
 *                         permanents it put onto the battlefield, or the cards it put into a hand; its effects may
 *                         also name the ability's own card its cost exiled, {@code cardsThisWay(EXILE)}), or, for
 *                         {@link StepKind#CREATE_TOKEN}, every permanent this resolution created; {@code null} for
 *                         none, an ability that is always created and names no object it is about. With a
 *                         {@code card}, only {@link StepKind#RETURN}: the permanents it put onto the battlefield, which
 *                         the ability is about besides that card ({@link #alsoAboutPutOntoBattlefield})
 * @param step             the step it waits for
 * @param effects          what it does
 * @param player           the player it is about ("that player's next turn", "their next upkeep",
 *                         {@code ActivePlayer.CHOSEN_PLAYER}; "its controller may draw up to two cards at the
 *                         beginning of the next turn's upkeep"), found as this resolves and bound to it: its
 *                         entry's non-targeting player, which its effects name as
 *                         {@code Subjects.triggeringPlayer()}; not created when the subject names none. A
 *                         {@code Subjects.targetPlayer()} of an ability about no step and no permanent is the target
 *                         of the spell or ability that creates it, which this effect declares; {@code null} for none
 * @param afterThisTurn    whether it waits past this turn ("of that player's next turn")
 * @param ifAnyStillExiled whether it has the intervening "if any of those cards remain exiled", "if that player hasn't
 *                         played the card" (CR 603.4)
 * @param alsoIfNothingHappened whether it does more than act on those objects, so it is created even when that step
 *                         did nothing
 * @param permanent        the permanents it is about when it is about no step ({@link #aboutAtNext}): its entry's
 *                         non-targeting objects, the first its triggering permanent and, of several, all of them its
 *                         triggering permanents, which it doesn't affect once they have left the battlefield
 *                         (CR 603.7c); not created when the subject names none. A {@code target()} subject is the
 *                         target of the spell or ability that creates it ("sacrifice target creature at the beginning
 *                         of the next end step"), which this effect declares; the delayed ability itself targets
 *                         nothing (CR 115.10a). {@code null} for none
 * @param orStep           another step it waits for, whichever begins first ("the next main phase": the precombat or
 *                         the postcombat main phase); {@code null} for none
 * @param thisTurn         whether it has the stated duration "this turn" ("at the beginning of your next main phase
 *                         this turn"): it ends with the turn if it hasn't triggered (CR 603.7b)
 * @param card             the card in a graveyard it is about when it is about no step ({@link #aboutCardAtNext}):
 *                         {@code Subjects.sourceCard()} or {@code Subjects.triggeringCards()}, bound to the graveyard
 *                         stay that subject names it in, so the ability doesn't affect that card once it has left that
 *                         graveyard (CR 603.7c, 400.7); not created when the subject names none, unless it does more
 *                         ({@code alsoIfNothingHappened}), nor, about a put step as well, when that step put none;
 *                         {@code null} for none
 * @param whileAnyStillExiled whether it has the stated duration "for as long as any of those cards remain exiled"
 *                         ({@link #forAsLongAsAnyRemainExiled}): it triggers every time its step begins, not only the
 *                         next time, and ends, without triggering, once none of the cards it is about is still in
 *                         that exile (CR 603.7b, 400.7)
 * @param interveningIf    the "if" after its trigger condition ("at the beginning of the next end step if this is still
 *                         on the battlefield"), checked as it triggers and again as it resolves (CR 603.4), together
 *                         with {@code ifAnyStillExiled}; {@code null} for none
 */
public record RegisterDelayedStepTriggerEffect(StepKind about, StepTrigger step, List<CardEffect> effects,
                                               PlayerSubject player, boolean afterThisTurn,
                                               boolean ifAnyStillExiled, boolean alsoIfNothingHappened,
                                               PermanentSubject permanent, StepTrigger orStep, boolean thisTurn,
                                               CardSubject card, boolean whileAnyStillExiled,
                                               Condition interveningIf)
        implements CardEffect {

    public RegisterDelayedStepTriggerEffect {
        Objects.requireNonNull(step, "step");
        if (whileAnyStillExiled && (about != StepKind.EXILE || player != null || afterThisTurn || ifAnyStillExiled
                || alsoIfNothingHappened || permanent != null || orStep != null || thisTurn || card != null)) {
            throw new IllegalArgumentException("Only an ability about exiled cards, of no player, lasts for as long "
                    + "as any of them remain exiled");
        }
        effects = List.copyOf(effects);
        if (about == null && ifAnyStillExiled || about == null && card == null && !alsoIfNothingHappened) {
            throw new IllegalArgumentException("An ability about no step is always created and has no cards to check");
        }
        if (card != null && (about != null && about != StepKind.RETURN || permanent != null || afterThisTurn
                || !(card instanceof CardSubject.SourceCard || card instanceof CardSubject.TriggeringCards))) {
            throw new IllegalArgumentException("An ability about a card is about no step but a put step and no "
                    + "permanent, waits for the next such step, and is about the source card or the triggering card in "
                    + "its graveyard: " + card);
        }
        if (about != null && about != StepKind.EXILE && about != StepKind.CREATE_TOKEN && about != StepKind.SEEK
                && about != StepKind.RETURN && about != StepKind.CONJURE) {
            throw new IllegalArgumentException("A delayed ability is about exiled, sought or conjured cards, cards put "
                    + "into a hand, or permanents created or put onto the battlefield: " + about);
        }
        if (player != null && player.declaresTarget() && (about != null || permanent != null
                || !(player instanceof PlayerSubject.TargetPlayer))) {
            throw new IllegalArgumentException("The step that did it declares the target: " + player);
        }
        if (permanent != null && about != null) {
            throw new IllegalArgumentException("An ability about a permanent is about no step: " + permanent);
        }
        if (permanent != null && permanent.declaresTarget() && !(permanent instanceof PermanentSubject.Target)) {
            throw new IllegalArgumentException("An ability about a target is about the target the effect declares: "
                    + permanent);
        }
        if ((thisTurn || orStep != null)
                && (about != null || permanent != null || player != null || afterThisTurn || card != null)) {
            throw new IllegalArgumentException(
                    "Only an ability about nothing waits for either of two steps or this turn");
        }
        if (ifAnyStillExiled && alsoIfNothingHappened) {
            throw new IllegalArgumentException("With no cards exiled none remains exiled, so it could never trigger");
        }
        if (ifAnyStillExiled && about != StepKind.EXILE && about != StepKind.SEEK) {
            throw new IllegalArgumentException("Only exiled or sought cards can still be where they went: " + about);
        }
    }

    public RegisterDelayedStepTriggerEffect(StepKind about, StepTrigger step, List<CardEffect> effects,
                                            PlayerSubject player, boolean afterThisTurn, boolean ifAnyStillExiled,
                                            boolean alsoIfNothingHappened, PermanentSubject permanent,
                                            StepTrigger orStep, boolean thisTurn, CardSubject card) {
        this(about, step, effects, player, afterThisTurn, ifAnyStillExiled, alsoIfNothingHappened, permanent, orStep,
                thisTurn, card, false, null);
    }

    /** At the next {@code step}, {@code effects}, about no earlier step ("at the beginning of the next end step, …"). */
    public static RegisterDelayedStepTriggerEffect atNext(StepTrigger step, CardEffect... effects) {
        return new RegisterDelayedStepTriggerEffect(null, step, List.of(effects), null, false, false, true, null, null,
                false, null);
    }

    /**
     * At the beginning of the next turn's upkeep, {@code effects}, about no earlier step ("draw a card at the beginning
     * of the next turn's upkeep"): it waits past this turn, whoever's upkeep it is. "Target player draws a card at the
     * beginning of the next turn's upkeep" is {@code atNextTurnsUpkeep(new DrawCardEffect(1,
     * Subjects.triggeringPlayer())).ofThatPlayer(Subjects.targetPlayer())}.
     */
    public static RegisterDelayedStepTriggerEffect atNextTurnsUpkeep(CardEffect... effects) {
        return atNext(Triggers.upkeep(ActivePlayer.ANY), effects).waitingForALaterTurn();
    }

    /**
     * At the beginning of {@code player}'s next main phase this turn ({@code ActivePlayer.YOU}: "your next main phase
     * this turn"; {@code ActivePlayer.ANY}: "the next main phase this turn"), precombat or postcombat, {@code effects},
     * about no earlier step. It ends with the turn if no such main phase begins (CR 603.7b).
     */
    public static RegisterDelayedStepTriggerEffect atNextMainPhaseThisTurn(ActivePlayer player, CardEffect... effects) {
        return new RegisterDelayedStepTriggerEffect(null, Triggers.precombatMainPhase(player), List.of(effects), null,
                false, false, true, null, Triggers.postcombatMainPhase(player), true, null);
    }

    /**
     * At the beginning of {@code player}'s next main phase ({@code ActivePlayer.YOU}: "your next main phase"),
     * precombat or postcombat, whichever begins first, {@code effects}, about no earlier step. It has no stated duration,
     * so it waits for that main phase however many turns pass (CR 603.7b).
     */
    public static RegisterDelayedStepTriggerEffect atNextMainPhase(ActivePlayer player, CardEffect... effects) {
        return new RegisterDelayedStepTriggerEffect(null, Triggers.precombatMainPhase(player), List.of(effects), null,
                false, false, true, null, Triggers.postcombatMainPhase(player), false, null);
    }

    /**
     * At the next {@code step}, {@code effects} about this permanent ("transform this creature at the beginning of the
     * next upkeep"), the source of the spell or ability: not created when it has none.
     */
    public static RegisterDelayedStepTriggerEffect aboutSourceAtNext(StepTrigger step, CardEffect... effects) {
        return aboutAtNext(step, Subjects.source(), effects);
    }

    /**
     * At the next {@code step}, {@code effects} about the permanents {@code permanent} names ("put two +1/+1 counters
     * on it at the beginning of the next end step" of a creature that fought, {@code Subjects.triggering()}), as it
     * names them as this resolves: not created when it names none. {@code Subjects.target()} ("destroy target creature
     * at the beginning of the next end step", "target creature you control gets +3/+3 until end of turn. Sacrifice it at
     * the beginning of the next end step") declares the target, and the ability is about it. Its effects name "it" as
     * {@code Subjects.triggering()} and "them", of several, as {@code Subjects.triggeringAll()}.
     */
    public static RegisterDelayedStepTriggerEffect aboutAtNext(StepTrigger step, PermanentSubject permanent,
                                                               CardEffect... effects) {
        return new RegisterDelayedStepTriggerEffect(null, step, List.of(effects), null, false, false, true,
                Objects.requireNonNull(permanent, "permanent"), null, false, null);
    }

    /**
     * At the next {@code step}, {@code effects} about the card {@code card} names in a graveyard ("at the beginning of
     * the next end step, return that card to the battlefield"): {@code Subjects.sourceCard()} ("this card") or
     * {@code Subjects.triggeringCards()} ("that card", "it"). It is not created when that card is no longer in that
     * graveyard stay, as it could affect nothing (CR 603.7c, 400.7); {@link #evenIfNothingHappened} for one that does more
     * ("you lose 1 life and return this card to your hand").
     */
    public static RegisterDelayedStepTriggerEffect aboutCardAtNext(StepTrigger step, CardSubject card,
                                                                   CardEffect... effects) {
        return new RegisterDelayedStepTriggerEffect(null, step, List.of(effects), null, false, false, false, null,
                null, false, Objects.requireNonNull(card, "card"));
    }

    /**
     * This ability about a card in a graveyard ({@link #aboutCardAtNext}), about the permanents the last put or return
     * onto the battlefield made as well ("you may put a creature card ... onto the battlefield. If you do, return this
     * card to the battlefield attached to that creature at the beginning of the next end step"): its effects name them
     * as {@code Subjects.returnedThisResolution()}, each only while it is still on the battlefield (CR 603.7c, 400.7).
     * It is not created when that step put none that is still there, as it could not do what it says.
     */
    public RegisterDelayedStepTriggerEffect alsoAboutPutOntoBattlefield() {
        if (card == null) {
            throw new IllegalArgumentException("Only an ability about a card is also about what a put step put");
        }
        return new RegisterDelayedStepTriggerEffect(StepKind.RETURN, step, effects, player, afterThisTurn,
                ifAnyStillExiled, alsoIfNothingHappened, permanent, orStep, thisTurn, card, whileAnyStillExiled,
                interveningIf);
    }

    /** At {@code step}, {@code effects} about the cards the last exile step exiled. */
    public static RegisterDelayedStepTriggerEffect aboutExiled(StepTrigger step, CardEffect... effects) {
        return new RegisterDelayedStepTriggerEffect(StepKind.EXILE, step, List.of(effects), null, false, false, false,
                null, null, false, null);
    }

    /** At {@code step}, {@code effects} about the permanents created this way. */
    public static RegisterDelayedStepTriggerEffect aboutCreated(StepTrigger step, CardEffect... effects) {
        return new RegisterDelayedStepTriggerEffect(StepKind.CREATE_TOKEN, step, List.of(effects), null, false, false,
                false, null, null, false, null);
    }

    /** At {@code step}, {@code effects} about the cards the last seek put into a hand. */
    public static RegisterDelayedStepTriggerEffect aboutSought(StepTrigger step, CardEffect... effects) {
        return new RegisterDelayedStepTriggerEffect(StepKind.SEEK, step, List.of(effects), null, false, false, false,
                null, null, false, null);
    }

    /** At {@code step}, {@code effects} about the permanents the last put or return onto the battlefield made. */
    public static RegisterDelayedStepTriggerEffect aboutPutOntoBattlefield(StepTrigger step, CardEffect... effects) {
        return new RegisterDelayedStepTriggerEffect(StepKind.RETURN, step, List.of(effects), null, false, false,
                false, null, null, false, null);
    }

    /**
     * At {@code step}, {@code effects} about the cards the last {@link StepKind#RETURN} step put into a hand ("put all
     * cards you own exiled with it into your hand. At the beginning of the end step of your next turn, discard those
     * cards"): its effects name them as {@code Subjects.cardsThisWay(StepKind.RETURN)}, each only while it is still in
     * that hand stay (CR 603.7c, 400.7; following a card into a hidden zone is digital only). The same record as
     * {@link #aboutPutOntoBattlefield}: a return step whose cards went to a hand makes the ability about those cards.
     */
    public static RegisterDelayedStepTriggerEffect aboutPutIntoHand(StepTrigger step, CardEffect... effects) {
        return aboutPutOntoBattlefield(step, effects);
    }

    /**
     * At {@code step}, {@code effects} about the cards the last conjure step conjured ("conjure a duplicate of that
     * spell into your hand. Discard the duplicate at the beginning of your next end step"): its effects name them as
     * {@code Subjects.cardsThisWay(StepKind.CONJURE)}, each only while it is still in the zone stay it was conjured
     * into (CR 603.7c).
     */
    public static RegisterDelayedStepTriggerEffect aboutConjured(StepTrigger step, CardEffect... effects) {
        return new RegisterDelayedStepTriggerEffect(StepKind.CONJURE, step, List.of(effects), null, false, false,
                false, null, null, false, null);
    }

    /** This ability, waiting for a turn after this one ("at the beginning of your next turn's end step"). */
    public RegisterDelayedStepTriggerEffect waitingForALaterTurn() {
        return new RegisterDelayedStepTriggerEffect(about, step, effects, player, true, ifAnyStillExiled,
                alsoIfNothingHappened, permanent, orStep, thisTurn, card, whileAnyStillExiled,
                interveningIf);
    }

    /** This ability, about {@code thatPlayer} as well, waiting for a turn after this one. */
    public RegisterDelayedStepTriggerEffect ofThatPlayersNextTurn(PlayerSubject thatPlayer) {
        return new RegisterDelayedStepTriggerEffect(about, step, effects, Objects.requireNonNull(thatPlayer, "player"),
                true, ifAnyStillExiled, alsoIfNothingHappened, permanent, orStep, thisTurn, card, whileAnyStillExiled,
                interveningIf);
    }

    /**
     * This ability, about {@code thatPlayer} as well: the player is found as this resolves and bound to the ability,
     * which its effects name as {@code Subjects.triggeringPlayer()} ("its controller may draw up to two
     * cards at the beginning of the next turn's upkeep": {@code Subjects.controllerOf(Subjects.targetSpell())}; "they
     * draw a card at the beginning of the next end step"). With a {@code ActivePlayer.CHOSEN_PLAYER} step it waits for
     * that player's next step, whichever turn it is in ("return it to the battlefield tapped under its owner's control
     * at the beginning of their next upkeep": {@code Triggers.upkeep(ActivePlayer.CHOSEN_PLAYER)} and
     * {@code Subjects.ownersOf(Subjects.sourceCard())}). It is not created when that names no player.
     */
    public RegisterDelayedStepTriggerEffect ofThatPlayer(PlayerSubject thatPlayer) {
        return new RegisterDelayedStepTriggerEffect(about, step, effects, Objects.requireNonNull(thatPlayer, "player"),
                afterThisTurn, ifAnyStillExiled, alsoIfNothingHappened, permanent, orStep, thisTurn, card, whileAnyStillExiled,
                interveningIf);
    }

    /** This ability with "if any of those cards remain exiled". */
    public RegisterDelayedStepTriggerEffect onlyIfAnyStillExiled() {
        return new RegisterDelayedStepTriggerEffect(about, step, effects, player, afterThisTurn, true,
                alsoIfNothingHappened, permanent, orStep, thisTurn, card, whileAnyStillExiled,
                interveningIf);
    }

    /** This ability with "if that card is in your hand", of one about sought cards. */
    public RegisterDelayedStepTriggerEffect onlyIfStillInHand() {
        if (about != StepKind.SEEK) {
            throw new IllegalArgumentException("Only sought cards went to a hand: " + about);
        }
        return new RegisterDelayedStepTriggerEffect(about, step, effects, player, afterThisTurn, true,
                alsoIfNothingHappened, permanent, orStep, thisTurn, card, whileAnyStillExiled,
                interveningIf);
    }

    /** This ability with the intervening "if" {@code condition} ("at the beginning of the next end step if ..."). */
    public RegisterDelayedStepTriggerEffect onlyIf(Condition condition) {
        return new RegisterDelayedStepTriggerEffect(about, step, effects, player, afterThisTurn, ifAnyStillExiled,
                alsoIfNothingHappened, permanent, orStep, thisTurn, card, whileAnyStillExiled,
                Objects.requireNonNull(condition, "condition"));
    }

    @Override
    public PlayerRelation targetPlayerRelation() {
        return player == null ? PlayerRelation.ANY : player.targetRelation();
    }

    /**
     * The target of the spell or ability that creates an ability about its target: any permanent, removed by what the
     * ability does to it ("destroy / sacrifice it at the beginning of the next end step"); the card's target filter says
     * what it may be.
     */
    @Override
    public TargetSpec targetSpec() {
        if (player != null && player.declaresTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        return permanent != null && permanent.declaresTarget()
                ? TargetSpec.harmful(TargetPredicates.permanent()) : TargetSpec.NONE;
    }

    /**
     * This ability about exiled cards with the stated duration "for as long as any of those cards remain exiled"
     * ("exile all permanents. For as long as any of those cards remain exiled, at the beginning of each player's
     * upkeep, that player returns one of the exiled cards they own to the battlefield"): it triggers at the beginning
     * of every such step while one of those cards is still in that exile, and ends once none is (CR 603.7b). Its effects
     * name the cards still exiled as {@code Subjects.cardsThisWay(StepKind.EXILE)} and the active player as
     * {@code Subjects.activePlayer()}.
     */
    public RegisterDelayedStepTriggerEffect forAsLongAsAnyRemainExiled() {
        return new RegisterDelayedStepTriggerEffect(about, step, effects, player, afterThisTurn, ifAnyStillExiled,
                alsoIfNothingHappened, permanent, orStep, thisTurn, card, true, interveningIf);
    }

    /** This ability, which does more than act on those objects ("..., then draw a card"). */
    public RegisterDelayedStepTriggerEffect evenIfNothingHappened() {
        return new RegisterDelayedStepTriggerEffect(about, step, effects, player, afterThisTurn, ifAnyStillExiled,
                true, permanent, orStep, thisTurn, card, whileAnyStillExiled,
                interveningIf);
    }
}
