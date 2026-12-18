package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CastAnnouncerTest {

    private static CastRequest open() {
        return CastRequest.forCard(UUID.randomUUID()).openSteps(EnumSet.allOf(CastStep.class)).build();
    }

    @Nested
    @DisplayName("Announcing the face")
    class Face {

        @Test
        @DisplayName("Casting the Adventure marks the request as an Adventure cast and closes only the face step")
        void adventure() {
            CastRequest request = CastAnnouncer.withFace(open(), SpellFace.ADVENTURE);

            assertThat(request.adventure()).isTrue();
            assertThat(request.xValue()).isZero();
            assertThat(request.openSteps()).doesNotContain(CastStep.FACE)
                    .contains(CastStep.MODES, CastStep.KICKER, CastStep.X, CastStep.TARGETS);
        }

        @Test
        @DisplayName("Casting a modal double-faced card's back face selects it with X 1")
        void backFace() {
            CastRequest request = CastAnnouncer.withFace(open(), SpellFace.BACK_FACE);

            assertThat(request.xValue()).isEqualTo(1);
            assertThat(request.adventure()).isFalse();
            assertThat(request.isOpen(CastStep.FACE)).isFalse();
        }

        @Test
        @DisplayName("Casting the card itself changes nothing but the face step")
        void card() {
            CastRequest request = CastAnnouncer.withFace(open(), SpellFace.CARD);

            assertThat(request.xValue()).isZero();
            assertThat(request.adventure()).isFalse();
            assertThat(request.isOpen(CastStep.FACE)).isFalse();
        }

        @Test
        @DisplayName("A modal double-faced card whose spell chooses its face by a mode has its face announced, not asked as a mode")
        void modalDoubleFacedCardSelectsItsFaceByMode() {
            Card card = new Card();
            card.setBackFaceCard(new Card());
            card.setModalDoubleFaced(true);
            card.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Front", List.of()),
                    new ChooseOneEffect.ChooseOneOption("Back", List.of()))));
            Card withoutMode = new Card();
            withoutMode.setBackFaceCard(new Card());
            withoutMode.setModalDoubleFaced(true);

            assertThat(CastAnnouncer.selectsFace(card)).isTrue();
            assertThat(CastAnnouncer.selectsFace(withoutMode)).isFalse();
        }

        @Test
        @DisplayName("A card without an Adventure or a back face has only its own characteristics to cast")
        void characteristicsOfASingleFacedCard() {
            Card card = new Card();

            assertThat(CastAnnouncer.characteristics(card, SpellFace.CARD)).isSameAs(card);
            assertThat(CastAnnouncer.characteristics(card, SpellFace.ADVENTURE)).isNull();
            assertThat(CastAnnouncer.characteristics(card, SpellFace.BACK_FACE)).isNull();
        }

        @Test
        @DisplayName("The faces a kind of spell admits are only the faces the card has that it admits")
        void facesWhereAdmits() {
            Card card = new Card();

            assertThat(CastAnnouncer.facesWhere(card, face -> true)).containsExactly(SpellFace.CARD);
            assertThat(CastAnnouncer.facesWhere(card, face -> false)).isEmpty();
        }
    }

    @Nested
    @DisplayName("An additional mode a permission gives")
    class AdditionalMode {

        private static List<ChooseOneEffect.ChooseOneOption> options(int count) {
            return java.util.stream.IntStream.range(0, count)
                    .mapToObj(i -> new ChooseOneEffect.ChooseOneOption("mode " + i, List.of())).toList();
        }

        @Test
        @DisplayName("A \"choose one\" spell may choose two modes")
        void chooseOneMayChooseTwo() {
            ChooseOneEffect modal = new ChooseOneEffect(options(3));

            ChooseOneEffect widened = SpellCastingService.withAdditionalMode(modal);

            assertThat(widened.choicesRequired()).isEqualTo(1);
            assertThat(widened.choicesMax()).isEqualTo(2);
            assertThat(widened.options()).isEqualTo(modal.options());
        }

        @Test
        @DisplayName("A spell that may already choose every mode is unchanged")
        void everyModeAlreadyChosenIsUnchanged() {
            ChooseOneEffect modal = new ChooseOneEffect(options(2), false, 1, 2, false);

            assertThat(SpellCastingService.withAdditionalMode(modal)).isSameAs(modal);
        }
    }

    @Nested
    @DisplayName("Announcing the modes")
    class Modes {

        @Test
        @DisplayName("A \"choose one\" spell names its mode by its index")
        void chooseOne() {
            ChooseOneEffect modal = new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("first mode", List.of()),
                    new ChooseOneEffect.ChooseOneOption("second mode", List.of())));

            CastRequest request = CastAnnouncer.withModes(open(), modal, List.of(1));

            assertThat(modal.decodeModeIndices(request.xValue())).containsExactly(1);
            assertThat(request.isOpen(CastStep.MODES)).isFalse();
        }

        @Test
        @DisplayName("A \"choose one or more\" spell names every mode chosen")
        void oneOrMore() {
            ChooseOneEffect modal = ChooseOneEffect.oneOrMore(List.of(
                    new ChooseOneEffect.ChooseOneOption("first mode", List.of()),
                    new ChooseOneEffect.ChooseOneOption("second mode", List.of()),
                    new ChooseOneEffect.ChooseOneOption("third mode", List.of())));

            CastRequest request = CastAnnouncer.withModes(open(), modal, List.of(0, 2));

            assertThat(modal.decodeModeIndices(request.xValue())).containsExactly(0, 2);
        }

        @Test
        @DisplayName("A spell that chooses any number of modes when kicked names its one mode the cast decodes unkicked")
        void oneModeOfASpellThatChoosesMoreWhenKicked() {
            ChooseOneEffect modal = ChooseOneEffect.anyNumberWhen(List.of(
                    new ChooseOneEffect.ChooseOneOption("first mode", List.of()),
                    new ChooseOneEffect.ChooseOneOption("second mode", List.of()),
                    new ChooseOneEffect.ChooseOneOption("third mode", List.of())), new Kicked());

            CastRequest request = CastAnnouncer.withModes(open(), modal, List.of(2));

            assertThat(modal.decodeModeIndices(request.xValue(), modal.effectiveChoicesMax(false)))
                    .containsExactly(2);
        }

        @Test
        @DisplayName("A kicked spell that chooses any number of modes may name none, which the cast decodes (CR 107.1c)")
        void noModeOfAKickedSpellThatChoosesAnyNumber() {
            ChooseOneEffect modal = ChooseOneEffect.anyNumberWhen(List.of(
                    new ChooseOneEffect.ChooseOneOption("first mode", List.of()),
                    new ChooseOneEffect.ChooseOneOption("second mode", List.of())), new Kicked());

            CastRequest request = CastAnnouncer.withModes(open(), modal, List.of());

            assertThat(modal.decodeModeIndices(request.xValue(), modal.effectiveChoicesMax(true))).isEmpty();
        }
    }

    @Nested
    @DisplayName("Announcing X")
    class X {

        @Test
        @DisplayName("A spell's X is its request's X")
        void spellX() {
            CastRequest request = CastAnnouncer.withX(open(), 3, false);

            assertThat(request.xValue()).isEqualTo(3);
            assertThat(request.modalXValue()).isNull();
            assertThat(request.isOpen(CastStep.X)).isFalse();
        }

        @Test
        @DisplayName("A modal spell's or back face's X goes beside the X that selects its modes or its face")
        void modalX() {
            CastRequest request = CastAnnouncer.withX(CastAnnouncer.withFace(open(), SpellFace.BACK_FACE), 2, true);

            assertThat(request.xValue()).isEqualTo(1);
            assertThat(request.modalXValue()).isEqualTo(2);
            assertThat(request.isOpen(CastStep.X)).isFalse();
        }
    }

    @Nested
    @DisplayName("Whether the cast session asks every cost of a face")
    class SessionAsksEveryCastCost {

        @Test
        @DisplayName("A face with no additional cost and no kicker has every cost asked")
        void noCostIsAsked() {
            assertThat(SpellCastingService.sessionAsksEveryCastCost(new Card())).isTrue();
        }

        @Test
        @DisplayName("A kicker that is only mana is asked")
        void manaKickerIsAsked() {
            Card card = new Card();
            card.addStaticEffect(new KickerEffect("{4}"));

            assertThat(SpellCastingService.sessionAsksEveryCastCost(card)).isTrue();
        }

        @Test
        @DisplayName("A kicker that taps a permanent is asked")
        void tapKickerIsAsked() {
            Card card = new Card();
            card.addStaticEffect(KickerEffect.tap(new PermanentIsCreaturePredicate(), "an untapped creature"));

            assertThat(SpellCastingService.sessionAsksEveryCastCost(card)).isTrue();
        }

        @Test
        @DisplayName("A kicker with {X} is asked")
        void xKickerIsAsked() {
            Card card = new Card();
            card.addStaticEffect(new KickerEffect("{X}"));

            assertThat(SpellCastingService.sessionAsksEveryCastCost(card)).isTrue();
        }

        @Test
        @DisplayName("An \"[A] or [B]\" cost whose side exiles several graveyard cards is asked")
        void graveyardExileSideIsAsked() {
            Card card = new Card();
            card.addCastingCost(AnyOfCost.of(new ExileCardsFromGraveyardCost(2, null), new PayManaCost("{1}{W}")));

            assertThat(SpellCastingService.sessionAsksEveryCastCost(card)).isTrue();
        }

        @Test
        @DisplayName("A cost that discards a card is asked as a side, but leaves a lone single discard to the cast")
        void singleDiscardIsACostsStepQuestionOnlyAsASide() {
            com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost discard =
                    new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(null, null);

            assertThat(CastAnnouncer.asksCards(discard, true)).isTrue();
            assertThat(CastAnnouncer.asksCards(discard, false)).isFalse();
        }

        @Test
        @DisplayName("A cost that taps creatures for teamwork is asked")
        void teamworkIsAsked() {
            Card card = new Card();
            card.addCastingCost(new com.github.laxika.magicalvibes.model.effect.TeamworkCost(2));

            assertThat(SpellCastingService.sessionAsksEveryCastCost(card)).isTrue();
        }

        @Test
        @DisplayName("Escalate and entwine are asked, whatever each payment takes")
        void escalateAndEntwineAreAsked() {
            Card escalate = new Card();
            escalate.addCastingCost(com.github.laxika.magicalvibes.model.effect.EscalateCost.escalate(
                    new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(null, null)));
            Card entwine = new Card();
            entwine.addCastingCost(com.github.laxika.magicalvibes.model.effect.EscalateCost.entwine("{2}"));

            assertThat(SpellCastingService.sessionAsksEveryCastCost(escalate)).isTrue();
            assertThat(SpellCastingService.sessionAsksEveryCastCost(entwine)).isTrue();
        }

        @Test
        @DisplayName("A spell whose only targets are those it divides an amount among is asked its division")
        void dividedSpellIsAsked() {
            Card card = new Card();
            card.addSpellEffect(new com.github.laxika.magicalvibes.model.effect.PreventDividedDamageEffect(3));

            assertThat(SpellCastingService.sessionAsksEveryCastCost(card)).isTrue();
        }

        @Test
        @DisplayName("A spell that divides an amount and also targets one other thing is asked both")
        void divisionBesideAnotherTargetIsAsked() {
            Card card = new Card();
            card.addSpellEffect(com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect
                    .chosenAmongAnyTargets(5));
            card.target(new com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter(
                    new com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate(
                            com.github.laxika.magicalvibes.model.filter.PlayerRelation.OPPONENT),
                    "Target must be an opponent"))
                    .addSpellEffect(new com.github.laxika.magicalvibes.model.effect.GainLifeEffect(5,
                            com.github.laxika.magicalvibes.model.effect.Subjects.targetPlayer()));

            assertThat(SpellCastingService.sessionAsksEveryCastCost(card)).isTrue();
        }

        @Test
        @DisplayName("A \"choose one\" spell with a mode that divides an amount among its targets has the division asked")
        void chooseOneModeDividingAnAmountIsAsked() {
            Card card = new Card();
            card.addSpellEffect(new ChooseOneEffect(dividingAndDrawingModes()));

            assertThat(SpellCastingService.sessionAsksEveryCastCost(card)).isTrue();
        }

        @Test
        @DisplayName("A spell that may choose a dividing mode with another isn't one")
        void dividingModeChosenWithAnotherIsNotAsked() {
            Card card = new Card();
            card.addSpellEffect(new ChooseOneEffect(dividingAndDrawingModes(), false, 1, 2, false));

            assertThat(SpellCastingService.sessionAsksEveryCastCost(card)).isFalse();
        }

        private static List<ChooseOneEffect.ChooseOneOption> dividingAndDrawingModes() {
            return List.of(
                    new ChooseOneEffect.ChooseOneOption("Prevent",
                            new com.github.laxika.magicalvibes.model.effect.PreventDividedDamageEffect(3)),
                    new ChooseOneEffect.ChooseOneOption("Draw",
                            new com.github.laxika.magicalvibes.model.effect.DrawCardEffect(1)));
        }
    }
}
