package com.github.laxika.magicalvibes.service.effect.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.service.cost.ChosenCost;
import com.github.laxika.magicalvibes.service.cost.CostObjects;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * The additional costs of a spell being cast, in the order of its text with those granted to it last, as its caster
 * announced them (CR 601.2b). An "[A] or [B]" cost is the side its caster pays.
 */
public record AdditionalCosts(List<Part> parts) {

    public AdditionalCosts {
        parts = List.copyOf(parts);
    }

    /**
     * One of the costs with the objects its caster named to pay it, cards as the cards themselves, so a cost paid
     * before can't shift them.
     *
     * @param cost       the cost, the side paid of an "[A] or [B]" one
     * @param chosenFrom the "[A] or [B]" cost it is a side of, or {@code null}
     * @param objects    the objects named, none when it takes none or its caster named none
     */
    public record Part(CostEffect cost, AnyOfCost chosenFrom, CostObjects objects) {

        public Part {
            Objects.requireNonNull(cost, "cost");
            Objects.requireNonNull(objects, "objects");
        }

        /** Whether its caster chose not to pay it, as "you may" lets them: they named nothing for it. */
        public boolean declined() {
            return objects.isEmpty() && switch (cost) {
                case SacrificePermanentCost sacrifice -> sacrifice.optional();
                case CollectEvidenceCost evidence -> evidence.optional();
                case PutCounterOnControlledCreatureCost counters -> counters.optional();
                case RevealCardFromHandCost reveal -> reveal.optional();
                case CasualtyCost ignored -> true;
                case TeamworkCost ignored -> true;
                default -> false;
            };
        }
    }

    /** One payment of objects or life a cast owes, with the X it is paid for. */
    public record Owed(ChosenCost chosen, int xValue) {

        /** The costs of {@code owed} with their objects. */
        public static List<ChosenCost> chosen(List<Owed> owed) {
            return owed.stream().map(Owed::chosen).toList();
        }
    }

    /** The first of the costs that is a {@code type}. */
    public <C extends CostEffect> Optional<C> find(Class<C> type) {
        return parts.stream().map(Part::cost).filter(type::isInstance).map(type::cast).findFirst();
    }

    /** The objects named for the first of the costs that is a {@code type}; none without one. */
    public CostObjects objectsOf(Class<? extends CostEffect> type) {
        return parts.stream().filter(part -> type.isInstance(part.cost())).map(Part::objects).findFirst()
                .orElse(CostObjects.NONE);
    }

    /** Whether the caster named objects to pay a cost that is a {@code type}: what "if [it] was paid" asks. */
    public boolean paidWithObjects(Class<? extends CostEffect> type) {
        return !objectsOf(type).isEmpty();
    }

    /** The costs that may be paid any number of times, as one; {@code null} when there is none. */
    public RepeatableAdditionalManaCost repeatable() {
        return RepeatableAdditionalManaCost.among(parts.stream().map(Part::cost).toList());
    }

    /** The mana among the costs that is part of the spell's total cost (CR 601.2f). */
    public String mana() {
        return parts.stream().map(Part::cost).filter(PayManaCost.class::isInstance)
                .map(cost -> ((PayManaCost) cost).manaCost()).collect(Collectors.joining());
    }

    /** Whether one of the costs sacrifices every permanent of a kind. */
    public boolean sacrificesAll() {
        return parts.stream().anyMatch(part -> part.cost() instanceof SacrificePermanentCost sacrifice
                && sacrifice.allForm());
    }

    /**
     * The X of a spell announced with {@code announcedX}: how many permanents its caster names to sacrifice, tap or
     * return any number of, when it has such a cost. It is known before the spell's targets are chosen.
     */
    public int xValue(int announcedX) {
        for (Part part : parts) {
            boolean countIsX = switch (part.cost()) {
                case SacrificePermanentCost sacrifice -> sacrifice.anyNumberForm();
                case ReturnPermanentToHandCost toHand -> toHand.anyNumber();
                case TapAnyNumberOfPermanentsCost ignored -> true;
                default -> false;
            };
            if (countIsX) {
                return part.objects().permanentIds().size();
            }
        }
        return announcedX;
    }

    /**
     * Why the mana of a side its caster chose couldn't be paid, in the words of the "[A] or [B]" cost of
     * {@code spell} it belongs to; empty when no such side is paid with mana, or its other side is life alone.
     */
    public Optional<String> unpaidSideMessage(Card spell) {
        return parts.stream().filter(part -> part.cost() instanceof PayManaCost && part.chosenFrom() != null
                        && !part.chosenFrom().isLifeOrMana())
                .map(part -> AdditionalSpellCostService.mustPayMessage(part.chosenFrom(), spell)).findFirst();
    }
}
