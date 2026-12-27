package com.github.laxika.magicalvibes.model.condition;

/**
 * A game-state condition attached to a conditional effect wrapper. Conditions are pure
 * data — evaluation lives in the engine's {@code ConditionEvaluationService}, which
 * switches exhaustively over this sealed hierarchy so that a missing condition is a
 * compile error rather than a silent runtime fallback.
 *
 * <p>A condition belongs to the family of what it is about, the grammatical subject of its "if", and implements that
 * family's interface; the evaluation service has one switch for each. Where two fit, the first of this list is it: "if
 * this creature attacked this turn" is about the source, not about the turn, and "if its mana value is at most the
 * number of cards in your graveyard" about the target.
 * <ol>
 * <li>{@link CombinedCondition}: not, all of, any of; a comparison of amounts; "a player who ...", "that permanent is
 *     ..."</li>
 * <li>{@link SourceCondition}: {@code Source..}, {@code Self..}, {@code Enchanted..}, {@code Equipped..}: the source
 *     and what is attached to, imprinted or exiled with it</li>
 * <li>{@link TargetCondition}: {@code Target..}: the target of the spell or ability</li>
 * <li>{@link TriggeringObjectCondition}: {@code Triggering..}: what the trigger event names</li>
 * <li>{@link CastCondition}: {@code Cast..}, {@code ..CostPaid}, {@code ..AsCast}: how the spell was cast</li>
 * <li>{@link ResolutionCondition}: what an earlier step or a cost did, "if you do"</li>
 * <li>{@link HistoryCondition}: {@code ..ThisTurn}, {@code ..LastTurn}, {@code ..ThisGame}: what happened before</li>
 * <li>{@link CombatCondition}: {@code Attack..}, {@code ..Attacks..}: who attacks whom</li>
 * <li>{@link TurnCondition}: {@code During..}, {@code ..Turn}, {@code ..Step}: the point the game is at</li>
 * <li>{@link PlayerCondition}: {@code Controller..}, {@code Controls..}: what players have or control now</li>
 * </ol>
 */
public sealed interface Condition permits
        CombinedCondition,
        SourceCondition,
        TargetCondition,
        TriggeringObjectCondition,
        CastCondition,
        ResolutionCondition,
        HistoryCondition,
        CombatCondition,
        TurnCondition,
        PlayerCondition {

    /** Human-readable condition name for log messages (e.g. "metalcraft", "equipped"). */
    String conditionName();

    /** Human-readable reason shown when the condition is not met (e.g. "fewer than three artifacts"). */
    String conditionNotMetReason();
}
