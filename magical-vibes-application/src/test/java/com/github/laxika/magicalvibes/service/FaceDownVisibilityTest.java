package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.a.AinokSurvivalist;
import com.github.laxika.magicalvibes.cards.a.AuguryRaven;
import com.github.laxika.magicalvibes.cards.e.ExaltedAngel;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The {@link GameText} references {@link FaceDownVisibility} makes: who may look at a face-down permanent (CR 708.5,
 * 724.4), a face-down spell (CR 708.4, 708.5) or a card exiled face down (CR 406.3), worked out as the reference is
 * made.
 */
@CardUsed({AinokSurvivalist.class, AuguryRaven.class, ExaltedAngel.class, GrizzlyBears.class})
@DisplayName("FaceDownVisibility references")
class FaceDownVisibilityTest extends BaseCardTest {

    @Nested
    @DisplayName("A reference to a permanent")
    class PermanentRef {

        @Test
        @DisplayName("A face-up permanent is named to every player")
        void faceUpPermanentIsNamedToEveryone() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());

            GameText.ObjectRef ref = FaceDownVisibility.ref(gd, bears);

            assertThat(ref.mayLook()).isEqualTo(GameText.ALL);
            assertThat(ref.renderFor(player2.getId())).isEqualTo("Grizzly Bears");
            assertThat(GameText.of(ref).renderPublic()).isEqualTo("Grizzly Bears");
        }

        @Test
        @DisplayName("A face-down permanent is named only to its controller")
        void faceDownPermanentIsNamedToItsController() {
            Permanent angel = faceDown(player1, new ExaltedAngel());

            GameText.ObjectRef ref = FaceDownVisibility.ref(gd, angel);

            assertThat(ref.mayLook()).containsExactly(player1.getId());
            assertThat(ref.renderFor(player1.getId())).isEqualTo("Exalted Angel");
            assertThat(ref.renderFor(player2.getId())).isEqualTo(Permanent.FACE_DOWN_PERMANENT);
            assertThat(ref.renderFor(null)).isEqualTo(Permanent.FACE_DOWN_PERMANENT);
        }

        @Test
        @DisplayName("After a control change it is named to its new controller, not to its owner")
        void controlChangeMovesTheLook() {
            Permanent angel = faceDown(player1, new ExaltedAngel());
            gd.playerBattlefields.get(player1.getId()).remove(angel);
            gd.playerBattlefields.get(player2.getId()).add(angel);

            GameText.ObjectRef ref = FaceDownVisibility.ref(gd, angel);

            assertThat(ref.mayLook()).containsExactly(player2.getId());
            assertThat(ref.renderFor(player1.getId())).isEqualTo(Permanent.FACE_DOWN_PERMANENT);
        }

        @Test
        @DisplayName("A phased-out face-down permanent is still named to its controller")
        void phasedOutPermanentIsNamedToItsController() {
            Permanent angel = faceDown(player1, new ExaltedAngel());
            gd.playerBattlefields.get(player1.getId()).remove(angel);
            gd.phasedOutPermanents.computeIfAbsent(player1.getId(), ignored -> new ArrayList<>()).add(angel);

            GameText.ObjectRef ref = FaceDownVisibility.ref(gd, angel);

            assertThat(ref.mayLook()).containsExactly(player1.getId());
        }

        @Test
        @DisplayName("The player controlling its controller may look at it too")
        void mindControllerMayLook() {
            Permanent angel = faceDown(player1, new ExaltedAngel());
            controlPlayer(player2, player1);

            GameText.ObjectRef ref = FaceDownVisibility.ref(gd, angel);

            assertThat(ref.mayLook()).containsExactlyInAnyOrder(player1.getId(), player2.getId());
            assertThat(ref.renderFor(player2.getId())).isEqualTo("Exalted Angel");
        }

        @Test
        @DisplayName("Who may look is fixed when the reference is made, not when it is read")
        void mayLookIsFixedWhenMade() {
            Permanent angel = faceDown(player1, new ExaltedAngel());
            GameText.ObjectRef ref = FaceDownVisibility.ref(gd, angel);

            gd.playerBattlefields.get(player1.getId()).remove(angel);
            gd.playerBattlefields.get(player2.getId()).add(angel);

            assertThat(ref.renderFor(player1.getId())).isEqualTo("Exalted Angel");
            assertThat(ref.renderFor(player2.getId())).isEqualTo(Permanent.FACE_DOWN_PERMANENT);
        }
    }

    @Nested
    @DisplayName("A reference to a stack entry")
    class StackEntryRef {

        @Test
        @DisplayName("A face-down spell is named only to its controller")
        void faceDownSpellIsNamedToItsController() {
            StackEntry spell = castFaceDown(player1, new AinokSurvivalist());

            GameText.ObjectRef ref = FaceDownVisibility.ref(gd, spell);

            assertThat(ref.mayLook()).containsExactly(player1.getId());
            assertThat(ref.renderFor(player1.getId())).isEqualTo("Ainok Survivalist");
            assertThat(ref.renderFor(player2.getId())).isEqualTo(StackEntry.FACE_DOWN_SPELL);
        }

        @Test
        @DisplayName("A face-down spell's description is read only by its controller")
        void faceDownSpellDescriptionIsReadByItsController() {
            StackEntry spell = castFaceDown(player1, new AinokSurvivalist());

            GameText.ObjectRef ref = FaceDownVisibility.descriptionRef(gd, spell);

            assertThat(ref.renderFor(player1.getId())).isEqualTo(spell.getDescription());
            assertThat(ref.renderFor(player2.getId()))
                    .isEqualTo(FaceDownVisibility.descriptionRef(gd, spell).renderPublic())
                    .isEqualTo(StackEntry.FACE_DOWN_SPELL);
        }

        @Test
        @DisplayName("An entry with no description is read as its card's name")
        void entryWithoutDescriptionReadsAsItsCard() {
            StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, new GrizzlyBears(), player1.getId(),
                    null, List.of());

            assertThat(FaceDownVisibility.descriptionRef(gd, entry).renderPublic()).isEqualTo("Grizzly Bears");
        }

        @Test
        @DisplayName("The player controlling the caster may look at the face-down spell too")
        void mindControllerMayLookAtSpell() {
            StackEntry spell = castFaceDown(player1, new AinokSurvivalist());
            controlPlayer(player2, player1);

            assertThat(FaceDownVisibility.ref(gd, spell).mayLook())
                    .containsExactlyInAnyOrder(player1.getId(), player2.getId());
        }
    }

    @Nested
    @DisplayName("A reference to a card")
    class CardRef {

        @Test
        @DisplayName("The card of a face-down spell is referred to as that spell")
        void cardOfFaceDownSpell() {
            Card survivalist = new AinokSurvivalist();
            castFaceDown(player1, survivalist);

            GameText.ObjectRef ref = FaceDownVisibility.ref(gd, survivalist);

            assertThat(ref.mayLook()).containsExactly(player1.getId());
            assertThat(ref.publicLabel()).isEqualTo(StackEntry.FACE_DOWN_SPELL);
        }

        @Test
        @DisplayName("The card of a face-down permanent is referred to as that permanent")
        void cardOfFaceDownPermanent() {
            Permanent angel = faceDown(player1, new ExaltedAngel());

            GameText.ObjectRef ref = FaceDownVisibility.ref(gd, angel.getCard());

            assertThat(ref.mayLook()).containsExactly(player1.getId());
            assertThat(ref.publicLabel()).isEqualTo(Permanent.FACE_DOWN_PERMANENT);
        }

        @Test
        @DisplayName("The card of a card exiled face down is referred to as that exiled card")
        void cardExiledFaceDown() {
            Card raven = new AuguryRaven();
            harness.setHand(player1, List.of(raven));
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.foretell(player1, 0);

            GameText.ObjectRef ref = FaceDownVisibility.ref(gd, raven);

            assertThat(ref).isEqualTo(FaceDownVisibility.exiledRef(gd, raven.getId()));
            assertThat(ref.mayLook()).containsExactly(player1.getId());
        }

        @Test
        @DisplayName("A card that is no face-down object is named to every player")
        void otherCardIsNamedToEveryone() {
            Card bears = new GrizzlyBears();
            harness.setHand(player1, List.of(bears));

            assertThat(FaceDownVisibility.ref(gd, bears).mayLook()).isEqualTo(GameText.ALL);
        }
    }

    @Nested
    @DisplayName("A reference to an exiled card")
    class ExiledRef {

        @Test
        @DisplayName("A foretold card is named to the player who foretold it and no one else")
        void foretoldCardIsNamedToItsForeteller() {
            Card raven = new AuguryRaven();
            harness.setHand(player1, List.of(raven));
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.foretell(player1, 0);

            GameText.ObjectRef ref = FaceDownVisibility.exiledRef(gd, raven.getId());

            assertThat(ref.mayLook()).containsExactly(player1.getId())
                    .isEqualTo(FaceDownVisibility.exileViewers(gd, raven.getId()));
            assertThat(ref.renderFor(player1.getId())).isEqualTo("Augury Raven");
            assertThat(ref.renderFor(player2.getId())).isEqualTo("a face-down card");
        }

        @Test
        @DisplayName("The player controlling the foreteller may look at the foretold card too")
        void mindControllerMayLookAtForetoldCard() {
            Card raven = new AuguryRaven();
            harness.setHand(player1, List.of(raven));
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.foretell(player1, 0);
            controlPlayer(player2, player1);

            GameText.ObjectRef ref = FaceDownVisibility.exiledRef(gd, raven.getId());

            assertThat(ref.mayLook()).containsExactlyInAnyOrder(player1.getId(), player2.getId());
            assertThat(ref.renderFor(player2.getId())).isEqualTo("Augury Raven");
            assertThat(FaceDownVisibility.mayLookAtExiledCard(gd, raven.getId(), player2.getId())).isTrue();
            assertThat(FaceDownVisibility.exiledCardIdShownTo(gd, raven.getId(), player2.getId()))
                    .isEqualTo(raven.getId());
        }

        @Test
        @DisplayName("A card exiled face down that no instruction lets anyone look at is named to no one")
        void faceDownExileWithoutLookIsNamedToNoOne() {
            Card bears = new GrizzlyBears();
            harness.inMutationScope(() -> gd.addToExile(player1.getId(), bears, null, true));

            GameText.ObjectRef ref = FaceDownVisibility.exiledRef(gd, bears.getId());

            assertThat(ref.mayLook()).isEmpty();
            assertThat(ref.renderFor(player1.getId())).isEqualTo("a face-down card");
        }

        @Test
        @DisplayName("A card exiled face up is named to every player")
        void faceUpExileIsNamedToEveryone() {
            Card bears = new GrizzlyBears();
            harness.inMutationScope(() -> gd.addToExile(player1.getId(), bears));

            assertThat(FaceDownVisibility.exiledRef(gd, bears.getId()).mayLook()).isEqualTo(GameText.ALL);
        }

        @Test
        @DisplayName("A card that isn't in exile can't be referred to as exiled")
        void cardOutsideExileIsRejected() {
            Card bears = new GrizzlyBears();

            assertThatThrownBy(() -> FaceDownVisibility.exiledRef(gd, bears.getId()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("The source of a floating effect")
    class EffectSource {

        @Test
        @DisplayName("A face-down source keeps its label for everyone and is named to its controller")
        void faceDownSourceIsNamedToItsController() {
            Permanent angel = faceDown(player1, new ExaltedAngel());

            GameText source = FaceDownVisibility.effectSource(gd, effectFrom(Permanent.FACE_DOWN_PERMANENT, angel));

            assertThat(source.renderFor(player1.getId())).isEqualTo("Exalted Angel");
            assertThat(source.renderFor(player2.getId())).isEqualTo(Permanent.FACE_DOWN_PERMANENT);
            assertThat(source.renderPublic()).isEqualTo(Permanent.FACE_DOWN_PERMANENT);
        }

        @Test
        @DisplayName("The player controlling the source's controller may read its name too")
        void mindControllerReadsTheName() {
            Permanent angel = faceDown(player1, new ExaltedAngel());
            controlPlayer(player2, player1);

            GameText source = FaceDownVisibility.effectSource(gd, effectFrom(Permanent.FACE_DOWN_PERMANENT, angel));

            assertThat(source.renderFor(player2.getId())).isEqualTo("Exalted Angel");
        }

        @Test
        @DisplayName("A face-up source, or one that has left the battlefield, reads as its label to everyone")
        void otherSourcesReadAsTheirLabel() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent angel = faceDown(player1, new ExaltedAngel());
            gd.playerBattlefields.get(player1.getId()).remove(angel);

            GameText faceUp = FaceDownVisibility.effectSource(gd, effectFrom("Grizzly Bears", bears));
            GameText departed = FaceDownVisibility.effectSource(gd, effectFrom(Permanent.FACE_DOWN_PERMANENT, angel));

            assertThat(faceUp.isSameForEveryone()).isTrue();
            assertThat(faceUp.renderPublic()).isEqualTo("Grizzly Bears");
            assertThat(departed.renderFor(player1.getId())).isEqualTo(Permanent.FACE_DOWN_PERMANENT);
        }

        @Test
        @DisplayName("An effect with no label has no source to show")
        void noLabelNoSource() {
            Permanent angel = faceDown(player1, new ExaltedAngel());

            assertThat(FaceDownVisibility.effectSource(gd, effectFrom(null, angel))).isNull();
        }

        private FloatingContinuousEffect effectFrom(String label, Permanent source) {
            return FloatingContinuousEffect.onPermanent(label, source.getId(), player1.getId(),
                    new CantBeBlockedEffect(), source.getId(), Duration.UNTIL_END_OF_TURN);
        }
    }

    /** {@code card} cast face down with morph by {@code player}, left on the stack. */
    private StackEntry castFaceDown(Player player, Card card) {
        harness.setHand(player, List.of(card));
        harness.addMana(player, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player, 0);
        StackEntry spell = gd.stack.getLast();
        assertThat(spell.isCastFaceDown()).isTrue();
        return spell;
    }

    /** {@code controller} controls {@code controlled} (CR 724.1). */
    private void controlPlayer(Player controller, Player controlled) {
        harness.inMutationScope(() -> gd.putFloatingEffect(FloatingContinuousEffect.onPlayer("Mindslaver", null,
                controller.getId(), new ControlPlayerEffect(controller.getId(), false), controlled.getId(),
                Duration.THROUGH_AFFECTED_PLAYERS_NEXT_TURN)));
        assertThat(gd.mindControllerPlayerId()).isEqualTo(controller.getId());
    }
}
