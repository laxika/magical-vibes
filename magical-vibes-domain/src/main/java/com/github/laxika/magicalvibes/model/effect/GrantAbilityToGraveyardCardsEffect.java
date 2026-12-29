package com.github.laxika.magicalvibes.model.effect;

import java.util.List;
import java.util.Objects;

/**
 * "[Target / each] [filter] card in your graveyard gains flashback until end of turn" (CR 702.34a), or another ability
 * that works from a graveyard ({@code ability}: harmonize, jump-start, embalm, unearth): each graveyard card
 * {@link #cards()} names gains it.
 *
 * <p>The subject says which cards: {@code Subjects.targetCard(filter, CONTROLLERS_GRAVEYARD)} for "target [filter]
 * card in your graveyard" (Snapcaster Mage, Dralnu, Songcrafter Mage; the effect declares that target, and a target
 * that left or stopped matching gains nothing, CR 608.2b), {@code Subjects.cardsInYourGraveyard(filter)} for "each
 * [filter] card in your graveyard" (Past in Flames, Backdraft Hellkite, Ghost Ark), {@code cardsInGraveyards(
 * eachPlayer(), filter)} for every graveyard (Otaria).</p>
 *
 * <p>In a spell slot (a spell, a triggered or activated ability) it is a one-shot grant: the cards are found as it
 * resolves (CR 611.2c, so a card put into the graveyard later gains nothing) and each gains the ability until end of
 * turn or until it leaves the graveyard (CR 400.7). In a static slot (Lier, Return the Past, Iroh, Otaria) it grants
 * flashback to every card an {@link CardSubject.InGraveyards} subject names while the source is active; the casting
 * path reads it there ({@code CastingPermissionService.staticFlashbackCosts}). A card keeps its own flashback; the
 * grant is another one, and either cost may be paid.</p>
 *
 * @param cards                 the graveyard cards that gain the ability
 * @param ability               what they gain
 * @param cost                  the granted ability's fixed cost ("with flashback cost {2}{R}{G}", "unearth {3}"), or
 *                              {@code null} for each card's mana cost
 * @param withoutPayingManaCost flashback: the card is cast without paying its mana cost (Archmage's Newt saddled)
 */
public record GrantAbilityToGraveyardCardsEffect(CardSubject cards, GrantedCardAbilityEffect.Ability ability,
                                                 String cost, boolean withoutPayingManaCost) implements CardEffect {

    public GrantAbilityToGraveyardCardsEffect {
        Objects.requireNonNull(cards, "cards");
        Objects.requireNonNull(ability, "ability");
    }

    /** The cards {@code cards} names gain flashback at their mana cost. */
    public static GrantAbilityToGraveyardCardsEffect flashback(CardSubject cards) {
        return granting(GrantedCardAbilityEffect.Ability.FLASHBACK, cards);
    }

    /** The cards {@code cards} names gain {@code ability} at their mana cost. */
    public static GrantAbilityToGraveyardCardsEffect granting(GrantedCardAbilityEffect.Ability ability,
                                                              CardSubject cards) {
        return new GrantAbilityToGraveyardCardsEffect(cards, ability, null, false);
    }

    /** The granted ability costs {@code cost} instead of each card's mana cost. */
    public GrantAbilityToGraveyardCardsEffect withCost(String cost) {
        return new GrantAbilityToGraveyardCardsEffect(cards, ability, cost, withoutPayingManaCost);
    }

    /** The cards are cast with the granted flashback without paying their mana cost. */
    public GrantAbilityToGraveyardCardsEffect castWithoutPayingManaCost() {
        return new GrantAbilityToGraveyardCardsEffect(cards, ability, cost, true);
    }

    /** The granted ability's name, for prompts and the log. */
    public String abilityName() {
        return switch (ability) {
            case FLASHBACK -> "flashback";
            case HARMONIZE -> "harmonize";
            case JUMP_START -> "jump-start";
            case EMBALM -> "embalm";
            case UNEARTH -> "unearth";
            case WARP -> "warp";
        };
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return cards.targetGraveyardCards();
    }

    @Override
    public TargetSpec targetSpec() {
        return cards.targetSpec();
    }
}
