package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.b.BaralChiefOfCompliance;
import com.github.laxika.magicalvibes.cards.m.MindSpring;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A card cast while an effect resolves "by paying {N} rather than paying its mana cost" from exile, a graveyard or a
 * hand is cast for {N} as an alternative cost (CR 118.9), its cost increases and reductions applied to that {N}
 * (CR 118.9d, 601.2f), the caster able to activate mana abilities before paying (CR 601.2g, 608.2g).
 */
class PaidResolutionCastTest extends BaseCardTest {

    private static final int BASE = 2;

    @Nested
    @DisplayName("From a graveyard")
    class FromGraveyard {

        @Test
        @DisplayName("Casts the card for {2} rather than its mana cost")
        void castsForTheGenericCost() {
            Pyroclasm pyroclasm = new Pyroclasm();
            harness.setGraveyard(player1, List.of(pyroclasm));

            resolvePaidCast(Subjects.cardsInYourGraveyard(null), List.of(), 2);
            assertThat(harness.promptText(player1)).contains("by paying {2}");
            harness.handleMayAbilityChosen(player1, true);

            assertCastFor(pyroclasm);
            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(pyroclasm);
        }

        @Test
        @DisplayName("Applies Thalia's increase to the {2}, so it costs {3}")
        void costIncreaseAppliesToTheGenericCost() {
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            Pyroclasm pyroclasm = new Pyroclasm();
            harness.setGraveyard(player1, List.of(pyroclasm));

            // Thalia also taxes the resolving spell's own {0}.
            resolvePaidCast(Subjects.cardsInYourGraveyard(null), List.of(), 4);
            harness.handleMayAbilityChosen(player1, true);

            assertCastFor(pyroclasm);
        }

        @Test
        @DisplayName("Applies Baral's reduction to the {2}, so it costs {1}")
        void costReductionAppliesToTheGenericCost() {
            harness.addToBattlefield(player1, new BaralChiefOfCompliance());
            Pyroclasm pyroclasm = new Pyroclasm();
            harness.setGraveyard(player1, List.of(pyroclasm));

            resolvePaidCast(Subjects.cardsInYourGraveyard(null), List.of(), 1);
            harness.handleMayAbilityChosen(player1, true);

            assertCastFor(pyroclasm);
        }

        @Test
        @DisplayName("Stays in the graveyard when its taxed {3} can't be paid")
        void staysWhenTheCostCantBePaid() {
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            Pyroclasm pyroclasm = new Pyroclasm();
            harness.setGraveyard(player1, List.of(pyroclasm));

            resolvePaidCast(Subjects.cardsInYourGraveyard(null), List.of(), 3);
            harness.handleMayAbilityChosen(player1, true);

            assertThat(gd.stack).noneMatch(entry -> entry.getCard() == pyroclasm);
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(pyroclasm);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
        }

        @Test
        @DisplayName("A targeted spell chooses its target, then pays {2} for it")
        void targetedSpellPaysAfterItsTarget() {
            Shock shock = new Shock();
            harness.setGraveyard(player1, List.of(shock));

            resolvePaidCast(Subjects.cardsInYourGraveyard(null), List.of(), 2);
            harness.handleMayAbilityChosen(player1, true);
            harness.handlePermanentChosen(player1, player2.getId());

            assertCastFor(shock);
        }

        @Test
        @DisplayName("A spell with {X} is cast for {2} with X = 0, no X being asked")
        void xSpellIsCastWithXZero() {
            MindSpring mindSpring = new MindSpring();
            harness.setGraveyard(player1, List.of(mindSpring));

            resolvePaidCast(Subjects.cardsInYourGraveyard(null), List.of(), 2);
            harness.handleMayAbilityChosen(player1, true);

            assertCastFor(mindSpring);
            assertThat(gd.stack).filteredOn(entry -> entry.getCard() == mindSpring)
                    .singleElement().satisfies(entry -> assertThat(entry.getXValue()).isZero());
        }

        @Test
        @DisplayName("A split card's half is cast for {2}, Thalia's increase making it {3}")
        void splitHalfPaysTheTaxedGenericCost() {
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            harness.addToBattlefield(player2, new AngelicChorus());
            WearTear wearTear = new WearTear();
            harness.setGraveyard(player1, List.of(wearTear));

            resolvePaidCast(Subjects.cardsInYourGraveyard(null), List.of(), 4);
            harness.handleMayAbilityChosen(player1, true);
            // Wear has no artifact to target, so Tear, the only half that can be cast, is cast unasked (CR 709.3a).
            harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Angelic Chorus"));

            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Tear"));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }
    }

    @Nested
    @DisplayName("From exile")
    class FromExile {

        @Test
        @DisplayName("Applies Thalia's increase to the {2}, so it costs {3}")
        void costIncreaseAppliesToTheGenericCost() {
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            Pyroclasm pyroclasm = new Pyroclasm();
            harness.setExile(player1, List.of(pyroclasm));

            resolvePaidCast(Subjects.exiledCards(null), List.of(), 4);
            assertThat(harness.promptText(player1)).contains("by paying {2}");
            harness.handleMayAbilityChosen(player1, true);

            assertCastFor(pyroclasm);
            assertThat(gd.findExiledCard(pyroclasm.getId())).isNull();
        }

        @Test
        @DisplayName("The {2} may be paid by tapping lands while the payment is asked")
        void costIsPaidWithUntappedLands() {
            Permanent first = harness.addToBattlefieldAndReturn(player1, new Mountain());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new Mountain());
            Pyroclasm pyroclasm = new Pyroclasm();
            harness.setExile(player1, List.of(pyroclasm));

            resolvePaidCast(Subjects.exiledCards(null), List.of(), 0);
            harness.handleMayAbilityChosen(player1, true);

            // Short of the {2}, its caster may activate mana abilities before paying (CR 601.2g).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
            harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(first));
            harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(second));
            harness.handleListChoice(player1, CastAnnouncer.PAY);

            assertCastFor(pyroclasm);
            assertThat(first.isTapped()).isTrue();
            assertThat(second.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Declining the payment leaves the card in exile")
        void decliningThePaymentLeavesTheCard() {
            Permanent first = harness.addToBattlefieldAndReturn(player1, new Mountain());
            harness.addToBattlefieldAndReturn(player1, new Mountain());
            Pyroclasm pyroclasm = new Pyroclasm();
            harness.setExile(player1, List.of(pyroclasm));

            resolvePaidCast(Subjects.exiledCards(null), List.of(), 0);
            harness.handleMayAbilityChosen(player1, true);
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).noneMatch(entry -> entry.getCard() == pyroclasm);
            assertThat(gd.findExiledCard(pyroclasm.getId())).isNotNull();
            assertThat(first.isTapped()).isFalse();
        }

        @Test
        @DisplayName("A split card's half is cast for {2}, Thalia's increase making it {3}")
        void splitHalfPaysTheTaxedGenericCost() {
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            harness.addToBattlefield(player2, new AngelicChorus());
            WearTear wearTear = new WearTear();
            harness.setExile(player1, List.of(wearTear));

            resolvePaidCast(Subjects.exiledCards(null), List.of(), 4);
            harness.handleMayAbilityChosen(player1, true);
            // Wear has no artifact to target, so Tear, the only half that can be cast, is cast unasked (CR 709.3a).
            harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Angelic Chorus"));

            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Tear"));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }
    }

    @Nested
    @DisplayName("From a hand")
    class FromHand {

        @Test
        @DisplayName("Casts the card for {2}, though its own mana cost can't be paid")
        void castsForTheGenericCost() {
            Pyroclasm pyroclasm = new Pyroclasm();

            resolvePaidCast(Subjects.cardsInYourHand(null), List.of(pyroclasm), 2);
            assertThat(harness.promptText(player1)).contains("by paying {2}");
            harness.handleMayAbilityChosen(player1, true);

            assertCastFor(pyroclasm);
            assertThat(gd.playerHands.get(player1.getId())).doesNotContain(pyroclasm);
        }

        @Test
        @DisplayName("Applies Thalia's increase to the {2}, so it costs {3}")
        void costIncreaseAppliesToTheGenericCost() {
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            Pyroclasm pyroclasm = new Pyroclasm();

            resolvePaidCast(Subjects.cardsInYourHand(null), List.of(pyroclasm), 4);
            harness.handleMayAbilityChosen(player1, true);

            assertCastFor(pyroclasm);
        }

        @Test
        @DisplayName("The {2} may be paid by tapping lands while the payment is asked")
        void costIsPaidWithUntappedLands() {
            Permanent first = harness.addToBattlefieldAndReturn(player1, new Mountain());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new Mountain());
            Pyroclasm pyroclasm = new Pyroclasm();

            resolvePaidCast(Subjects.cardsInYourHand(null), List.of(pyroclasm), 0);
            harness.handleMayAbilityChosen(player1, true);

            // Short of the {2}, its caster may activate mana abilities before paying (CR 601.2g).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
            harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(first));
            harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(second));
            harness.handleListChoice(player1, CastAnnouncer.PAY);

            assertCastFor(pyroclasm);
        }

        @Test
        @DisplayName("Declining the payment leaves the card in hand and the lands untapped")
        void decliningThePaymentLeavesTheCard() {
            Permanent first = harness.addToBattlefieldAndReturn(player1, new Mountain());
            harness.addToBattlefieldAndReturn(player1, new Mountain());
            Pyroclasm pyroclasm = new Pyroclasm();

            resolvePaidCast(Subjects.cardsInYourHand(null), List.of(pyroclasm), 0);
            harness.handleMayAbilityChosen(player1, true);
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).noneMatch(entry -> entry.getCard() == pyroclasm);
            assertThat(gd.playerHands.get(player1.getId())).contains(pyroclasm);
            assertThat(first.isTapped()).isFalse();
        }

        @Test
        @DisplayName("Stays in hand when its {2} can't be paid")
        void staysWhenTheCostCantBePaid() {
            Pyroclasm pyroclasm = new Pyroclasm();

            resolvePaidCast(Subjects.cardsInYourHand(null), List.of(pyroclasm), 1);
            harness.handleMayAbilityChosen(player1, true);

            assertThat(gd.stack).noneMatch(entry -> entry.getCard() == pyroclasm);
            assertThat(gd.playerHands.get(player1.getId())).contains(pyroclasm);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("A split card's half is cast for {2}, Thalia's increase making it {3}")
        void splitHalfPaysTheTaxedGenericCost() {
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            harness.addToBattlefield(player2, new AngelicChorus());
            WearTear wearTear = new WearTear();

            resolvePaidCast(Subjects.cardsInYourHand(null), List.of(wearTear), 4);
            harness.handleMayAbilityChosen(player1, true);
            // Wear has no artifact to target, so Tear, the only half that can be cast, is cast unasked (CR 709.3a).
            harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Angelic Chorus"));

            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Tear"));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        @Test
        @DisplayName("A split card's half cast without paying its mana cost pays Thalia's increase once")
        void freeSplitHalfPaysTheIncreaseOnce() {
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            harness.addToBattlefield(player2, new AngelicChorus());
            WearTear wearTear = new WearTear();

            Card spell = new Card();
            spell.setName("Free Recast");
            spell.setType(CardType.SORCERY);
            spell.setManaCost("{0}");
            spell.addSpellEffect(CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsInYourHand(null)));
            harness.setHand(player1, new ArrayList<>(List.of(spell, wearTear)));
            // Thalia taxes the resolving sorcery's {0} by {1}, then Tear's {0} by {1}.
            harness.addMana(player1, ManaColor.COLORLESS, 3);
            harness.castSorcery(player1, 0);
            harness.passBothPriorities();

            harness.handleMayAbilityChosen(player1, true);
            // Wear has no artifact to target, so Tear, the only half that can be cast, is cast unasked (CR 709.3a).
            harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Angelic Chorus"));

            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Tear"));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        }
    }

    /**
     * Casts and resolves a {0} sorcery reading "you may cast a card {@code cards} names by paying {2} rather than paying
     * its mana cost", with {@code otherHandCards} in hand beside it and {@code colorless} mana in the pool.
     */
    private void resolvePaidCast(CardSubject cards, List<Card> otherHandCards, int colorless) {
        Card spell = new Card();
        spell.setName("Paid Recast");
        spell.setType(CardType.SORCERY);
        spell.setManaCost("{0}");
        spell.addSpellEffect(CastCardEffect.of(cards).byPayingRatherThanManaCost(BASE));
        List<Card> hand = new ArrayList<>();
        hand.add(spell);
        hand.addAll(otherHandCards);
        harness.setHand(player1, hand);
        harness.addMana(player1, ManaColor.COLORLESS, colorless);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
    }

    private void assertCastFor(Card card) {
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == card);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
