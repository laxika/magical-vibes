package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * "The next time [drawer] would draw a card this turn, [effects] instead": registers a one-shot replacement effect of
 * that player's next draw this turn (CR 614.1a). As the ability resolves it becomes a floating effect on each player
 * {@code drawer} names that ends at cleanup ("this turn") or as it replaces a draw; its payload is this record
 * {@linkplain #bound bound} to the ability's last-known source card, its target and the X paid for it. {@code
 * DrawService} applies it in place of the draw (CR 614.6) by resolving {@code effects} as an entry of their own that
 * uses no stack: controlled by the ability's controller, with that card, target and X ({@code new XValue()}), the
 * source permanent the ability's ({@code Subjects.exiledWithSource()}), the replaced draw's player as
 * {@code Subjects.triggeringPlayer()}. A draw among {@code effects} is a draw of the modified event: the replacements
 * that already applied to the replaced draw don't apply to it again, every other one does (CR 614.5).
 * The replacement is applied even when the library is empty (CR 121.6a), and is completed before a sequence of draws
 * goes on (CR 121.6b). When several apply to one draw the drawing player chooses which (CR 616.1).
 *
 * <p>Words of Worship ({@code GainLifeEffect(5)}), Words of War ({@code DealDamageEffect.toAnyTarget(2)}, its target
 * chosen as the ability is activated), Urabrask, Heretic Praetor (the opponent's draw: {@code forDrawer(triggeringPlayer(),
 * ...)}), Ring of Ma'rûf, Mangara's Tome ({@code PutCardsIntoHandEffect(Subjects.topOf(Subjects.exiledWithSource()))}),
 * Aladdin's Lamp ({@code LookAtTopCardsEffect.putOneOnTopRestOnBottomRandom(new XValue())} + {@code DrawCardEffect}:
 * another Lamp's replacement applies to that draw, its ruling).
 *
 * @param drawer     whose next draw it replaces, named as the ability resolves; not a target
 * @param effects    what happens instead of the draw
 * @param sourceCard the ability's source card as it last existed; {@code null} on the card's own copy
 * @param targetId   the ability's target, read by {@code effects}; {@code null} on the card's own copy or without one
 * @param xValue     the X paid for the ability, read by {@code effects}; {@code 0} on the card's own copy
 */
public record RegisterNextDrawReplacementEffect(PlayerSubject drawer, List<CardEffect> effects, Card sourceCard,
                                                UUID targetId, int xValue) implements CardEffect {

    public RegisterNextDrawReplacementEffect {
        Objects.requireNonNull(drawer, "drawer");
        if (drawer.declaresTarget()) {
            throw new IllegalArgumentException("A next-draw replacement's drawer is not a target: " + drawer);
        }
        effects = List.copyOf(effects);
        if (effects.isEmpty()) {
            throw new IllegalArgumentException("A next-draw replacement replaces the draw with something");
        }
    }

    /** "The next time you would draw a card this turn, [effects] instead." */
    public static RegisterNextDrawReplacementEffect of(CardEffect... effects) {
        return forDrawer(Subjects.you(), effects);
    }

    /** "The next time [drawer] would draw a card this turn, [effects] instead." */
    public static RegisterNextDrawReplacementEffect forDrawer(PlayerSubject drawer, CardEffect... effects) {
        return new RegisterNextDrawReplacementEffect(drawer, List.of(effects), null, null, 0);
    }

    /** This replacement as it is registered: with the ability's last-known source card and its target. */
    public RegisterNextDrawReplacementEffect bound(Card sourceCard, UUID targetId) {
        return bound(sourceCard, targetId, 0);
    }

    /** This replacement as it is registered: with the ability's last-known source card, its target and its X. */
    public RegisterNextDrawReplacementEffect bound(Card sourceCard, UUID targetId, int xValue) {
        return new RegisterNextDrawReplacementEffect(drawer, effects, sourceCard, targetId, xValue);
    }

    /** The target of the replacing effects, chosen as the ability is put on the stack (Words of War). */
    @Override
    public TargetSpec targetSpec() {
        return effects.stream().map(CardEffect::targetSpec)
                .filter(spec -> !TargetSpec.NONE.equals(spec))
                .findFirst().orElse(TargetSpec.NONE);
    }
}
