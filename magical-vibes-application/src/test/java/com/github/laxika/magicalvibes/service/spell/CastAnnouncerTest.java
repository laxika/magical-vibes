package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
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
        @DisplayName("Casting a card with prototype prototyped marks the request and closes only the face step")
        void prototyped() {
            CastRequest request = CastAnnouncer.withFace(open(), SpellFace.PROTOTYPED);

            assertThat(request.prototyped()).isTrue();
            assertThat(request.forceAlternateCost()).isFalse();
            assertThat(request.isOpen(CastStep.FACE)).isFalse();
            assertThat(request.isOpen(CastStep.KICKER)).isTrue();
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
    @DisplayName("Which costs the costs step asks")
    class CostsStep {

        @Test
        @DisplayName("A cost that discards a card is asked as a side, but leaves a lone single discard to the cast")
        void singleDiscardIsACostsStepQuestionOnlyAsASide() {
            com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost discard =
                    new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(null, null);

            assertThat(CastAnnouncer.asksCards(discard, true)).isTrue();
            assertThat(CastAnnouncer.asksCards(discard, false)).isFalse();
        }
    }
}
