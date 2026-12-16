package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Casts made while something resolves through the cast session: the price a resolution cast is made for
 * (CR 118.9, 107.3b), the kicker it may pay on top of it (CR 702.33a) and the payment step that lets its caster
 * activate mana abilities before paying (CR 601.2g).
 */
@CardUsed({Blaze.class, BurstLightning.class, Mountain.class, Shock.class})
@DisplayName("Cast session")
class CastSessionServiceTest extends BaseCardTest {

    private static final CastSource.ResolutionCast FOR_MANA_COST =
            new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST);

    private CastSessionService session() {
        return GameTestEngineContext.get().getBean(CastSessionService.class);
    }

    private Card exiled(Card card) {
        harness.setExile(player1, List.of(card));
        return card;
    }

    private void cast(Card card, CastSource.ResolutionCast resolution) {
        session().castDuringResolution(gd, player1, card.getId(), resolution);
    }

    @Nested
    @DisplayName("A cast for a price instead of the mana cost")
    class Price {

        @Test
        @DisplayName("A cast without paying its mana cost puts the spell on the stack with no mana spent")
        void freeCastSpendsNoMana() {
            Card shock = exiled(new Shock());

            cast(shock, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
            assertThat(gd.findExiledCard(shock.getId())).isNull();
        }

        @Test
        @DisplayName("A free cast of an X spell isn't asked its X, which is 0")
        void freeCastOfXSpellHasXZero() {
            Card blaze = exiled(new Blaze());
            harness.addMana(player1, ManaColor.RED, 5);

            cast(blaze, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.interaction.activeInteraction()).isNotInstanceOf(PendingInteraction.XValueChoice.class);
            harness.handlePermanentChosen(player1, player2.getId());
            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isZero());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(5);
        }

        @Test
        @DisplayName("A cast by paying {2} rather than its mana cost spends two mana of any colour")
        void castForGenericSpendsThatMana() {
            Card shock = exiled(new Shock());
            harness.addMana(player1, ManaColor.GREEN, 2);

            cast(shock, FOR_MANA_COST.forGeneric(2));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A cast by paying {2} its caster can't pay, with no mana abilities to help, isn't made")
        void unpayableCastIsNotMade() {
            Card shock = exiled(new Shock());
            harness.addMana(player1, ManaColor.RED, 1);

            cast(shock, FOR_MANA_COST.forGeneric(2));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).isEmpty();
            assertThat(gd.findExiledCard(shock.getId())).isNotNull();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Kicker on a free cast")
    class KickerOnFreeCast {

        @Test
        @DisplayName("A free cast offers the kicker its caster can pay and casts the spell kicked for the kicker alone")
        void freeCastPaysKickerAlone() {
            Card burst = exiled(new BurstLightning());
            harness.addMana(player1, ManaColor.COLORLESS, 4);
            int lifeBefore = gd.playerLifeTotals.get(player2.getId());

            cast(burst, FOR_MANA_COST.forGeneric(0));
            assertThat(harness.optionLabels(player1))
                    .containsExactly("Pay the kicker cost ({4})", "Don't pay the kicker cost");
            harness.handleListChoice(player1, "Pay the kicker cost ({4})");
            harness.handlePermanentChosen(player1, player2.getId());
            harness.passBothPriorities();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 4);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A free cast whose caster can't pay the kicker isn't asked about it")
        void freeCastWithoutKickerMana() {
            Card burst = exiled(new BurstLightning());
            harness.addMana(player1, ManaColor.COLORLESS, 3);

            cast(burst, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isKicked()).isFalse());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(3);
        }
    }

    @Nested
    @DisplayName("The payment step")
    class PaymentStep {

        @Test
        @DisplayName("A cast its caster can pay with the mana they have isn't asked to pay")
        void payableCastIsNotAsked() {
            Card shock = exiled(new Shock());
            harness.addMana(player1, ManaColor.RED, 1);
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            cast(shock, FOR_MANA_COST);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
        }

        @Test
        @DisplayName("A cast its caster pays after tapping a land for mana at the payment step is made")
        void tapThenPay() {
            Card shock = exiled(new Shock());
            Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());

            cast(shock, FOR_MANA_COST);
            harness.handlePermanentChosen(player1, player2.getId());
            assertThat(harness.optionLabels(player1))
                    .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
            harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
            harness.handleListChoice(player1, CastAnnouncer.PAY);

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A cast still unpaid when its caster answers Pay is asked again")
        void payWithoutEnoughManaAsksAgain() {
            Card shock = exiled(new Shock());
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            cast(shock, FOR_MANA_COST);
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(harness.optionLabels(player1))
                    .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        }

        @Test
        @DisplayName("A cast still unpaid when its caster answers Pay and has no more mana to make isn't made")
        void payWithNoManaLeftFails() {
            Card shock = exiled(new Shock());
            Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            cast(shock, FOR_MANA_COST.forGeneric(3));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
            harness.handleListChoice(player1, CastAnnouncer.PAY);
            assertThat(harness.optionLabels(player1))
                    .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
            harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain) + 1);
            harness.handleListChoice(player1, CastAnnouncer.PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.findExiledCard(shock.getId())).isNotNull();
        }

        @Test
        @DisplayName("A cast its caster declines to pay isn't made and its card stays exiled")
        void declineLeavesCardExiled() {
            Card shock = exiled(new Shock());
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            cast(shock, FOR_MANA_COST);
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.findExiledCard(shock.getId())).isNotNull();
        }
    }
}
