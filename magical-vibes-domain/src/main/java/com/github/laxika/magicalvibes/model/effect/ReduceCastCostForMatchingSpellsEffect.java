package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Reduces cast cost of matching spells by the evaluated amount of generic mana.
 * Applied as a static effect from a permanent on the battlefield, or from a command-zone static
 * slot for abilities such as Eminence.
 *
 * <p>The {@code predicate} determines which spells are affected (e.g. historic, creature, artifact).
 * The {@code scope} determines whose spells are affected (SELF = controller, OPPONENT = opponents).
 * When {@code sourceZones} is non-empty, only spells cast from those zones are affected. When
 * {@code plotFromHandOnly} is true, the reduction applies only while plotting a card from hand.
 * When {@code faceDownOnly} is true, the reduction applies only to spells cast face down.
 * The {@code amount} is evaluated against the source permanent, so source-relative amounts
 * ({@code CountersOnSource}) express "for each counter on this creature" wordings. Floated on a player by a resolution
 * ("spells you cast this turn cost {2} less", {@link GrantStaticEffectToPlayerEffect}),
         the amount is fixed then and the
 * scope is judged from that player.
 *
 * <p>Examples:
 * <ul>
 *   <li>Jhoira's Familiar: {@code new ReduceCastCostForMatchingSpellsEffect(new CardIsHistoricPredicate(), 1, SELF)}</li>
 *   <li>Goblin Warchief: {@code new ReduceCastCostForMatchingSpellsEffect(new CardSubtypePredicate(GOBLIN), 1, SELF)}</li>
 *   <li>Danitha Capashen, Paragon: {@code new ReduceCastCostForMatchingSpellsEffect(new CardAnyOfPredicate(List.of(new CardSubtypePredicate(AURA), new CardSubtypePredicate(EQUIPMENT))), 1, SELF)}</li>
 *   <li>Herald of War: {@code new ReduceCastCostForMatchingSpellsEffect(anglesOrHumans, new CountersOnSource(CounterType.PLUS_ONE_PLUS_ONE), SELF)}</li>
 * </ul>
 */
public record ReduceCastCostForMatchingSpellsEffect(
        CardPredicate predicate,
        DynamicAmount amount,
        CostModificationScope scope,
        Set<Zone> sourceZones,
        boolean plotFromHandOnly,
        boolean faceDownOnly
) implements AmountsFixedWhenFloatedEffect {

    public ReduceCastCostForMatchingSpellsEffect(CardPredicate predicate, DynamicAmount amount,
                                                  CostModificationScope scope, Set<Zone> sourceZones,
                                                  boolean plotFromHandOnly) {
        this(predicate, amount, scope, sourceZones, plotFromHandOnly, false);
    }

    public ReduceCastCostForMatchingSpellsEffect(CardPredicate predicate, DynamicAmount amount,
                                                  CostModificationScope scope) {
        this(predicate, amount, scope, Set.of(), false, false);
    }

    /** Convenience for the common flat reduction ("matching spells cost {N} less to cast"). */
    public ReduceCastCostForMatchingSpellsEffect(CardPredicate predicate, int amount, CostModificationScope scope) {
        this(predicate, new Fixed(amount), scope, Set.of(), false, false);
    }

    /** Convenience for a flat reduction restricted to spells cast from the given zones. */
    public ReduceCastCostForMatchingSpellsEffect(CardPredicate predicate, int amount,
                                                 CostModificationScope scope, Set<Zone> sourceZones) {
        this(predicate, new Fixed(amount), scope, sourceZones, false, false);
    }

    /** Convenience for a flat reduction that applies only to plotting from hand. */
    public ReduceCastCostForMatchingSpellsEffect(CardPredicate predicate, int amount,
                                                 CostModificationScope scope, Set<Zone> sourceZones,
                                                 boolean plotFromHandOnly) {
        this(predicate, new Fixed(amount), scope, sourceZones, plotFromHandOnly, false);
    }

    /** Convenience for a flat reduction restricted to face-down spells. */
    public ReduceCastCostForMatchingSpellsEffect(CardPredicate predicate, int amount,
                                                  CostModificationScope scope, boolean faceDownOnly) {
        this(predicate, new Fixed(amount), scope, Set.of(), false, faceDownOnly);
    }

    /** Convenience for a flat reduction restricted to spells cast from one zone. */
    public ReduceCastCostForMatchingSpellsEffect(CardPredicate predicate, int amount,
                                                  CostModificationScope scope, Zone sourceZone) {
        this(predicate, new Fixed(amount), scope, Set.of(sourceZone), false, false);
    }

    @Override
    public CardEffect withAmountsFixed(UnaryOperator<DynamicAmount> fix) {
        return new ReduceCastCostForMatchingSpellsEffect(predicate, fix.apply(amount), scope, sourceZones,
                plotFromHandOnly, faceDownOnly);
    }
}
