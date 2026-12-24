package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import java.util.List;

/**
 * "Choose a source", "a source of your choice", "choose a source you control": as the effect resolves its controller
 * chooses a source of damage (CR 609.7a): a permanent, a spell on the stack, or any object referred to by an object on
 * the stack or by a prevention or redirection effect still waiting to apply, even one no longer in the zone it was in.
 * A source needn't be able to deal damage. Nothing is targeted. With one candidate it is chosen unasked (CR 608.2d).
 *
 * <p>A CHOOSE step that pauses at its end on the choice: the steps after it read the chosen object's id through
 * {@code Subjects.thisWay(StepKind.CHOOSE)} (a spell is recorded by its card's id, so a shield keyed to it also covers
 * the permanent that spell becomes, CR 609.7a).
 *
 * @param controlledBy whose sources may be chosen ("a source you control"): a permanent or a spell that player controls,
 *                     or an ability source whose damage that player controls; {@code null} for any source
 * @param filter       what the source must be ("a red source of your choice"), or {@code null} for any
 * @param label        how the prompt names {@code filter} ("red"), or {@code null}
 */
public record ChooseDamageSourceEffect(PlayerSubject controlledBy, PermanentPredicate filter, String label)
        implements CardEffect {

    /** "A source of your choice". */
    public static ChooseDamageSourceEffect any() {
        return new ChooseDamageSourceEffect(null, null, null);
    }

    /** "Choose a source you control". */
    public static ChooseDamageSourceEffect youControl() {
        return new ChooseDamageSourceEffect(Subjects.you(), null, null);
    }

    /** "A {@code label} source of your choice": one matching {@code filter}. */
    public static ChooseDamageSourceEffect matching(PermanentPredicate filter, String label) {
        return new ChooseDamageSourceEffect(null, filter, label);
    }

    /**
     * This, then {@code prevention} for the damage of the chosen source, which must still match as it would deal the
     * damage (CR 609.7b): the steps of one ability, or of a spell that does nothing else.
     */
    public List<CardEffect> andPrevent(PreventDamageEffect prevention) {
        PreventDamageEffect chosen = prevention.byChosenSource();
        return List.of(this, filter == null ? chosen : chosen.from(filter));
    }
}
