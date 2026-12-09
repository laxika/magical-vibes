package com.github.laxika.magicalvibes.model.text;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("GameText")
class GameTextTest {

    private static final UUID CONTROLLER = UUID.randomUUID();
    private static final UUID OPPONENT = UUID.randomUUID();

    private final Card angel = card("Exalted Angel");
    private final GameText.ObjectRef hiddenAngel =
            new GameText.ObjectRef(angel, Permanent.FACE_DOWN_PERMANENT, Set.of(CONTROLLER));
    private final GameText redirect = GameText.builder()
            .text("Redirect the damage to ").ref(hiddenAngel).text(".").build();

    @Nested
    @DisplayName("Rendering a hidden reference")
    class HiddenReference {

        @Test
        @DisplayName("A player who may look at the object reads its name")
        void namedToPlayerWhoMayLook() {
            assertThat(redirect.renderFor(CONTROLLER)).isEqualTo("Redirect the damage to Exalted Angel.");
        }

        @Test
        @DisplayName("A player who may not look at the object reads its public label")
        void maskedFromOtherPlayers() {
            assertThat(redirect.renderFor(OPPONENT)).isEqualTo("Redirect the damage to a face-down permanent.");
        }

        @Test
        @DisplayName("Nobody in particular reads the public label, also when the text is logged")
        void publicRenderingIsMasked() {
            assertThat(redirect.renderFor(null)).isEqualTo("Redirect the damage to a face-down permanent.");
            assertThat(redirect.renderPublic()).isEqualTo("Redirect the damage to a face-down permanent.");
            assertThat(redirect.toString()).isEqualTo("Redirect the damage to a face-down permanent.");
        }

        @Test
        @DisplayName("A reference rendered on its own for every player reads as its public label")
        void referenceRendersPublicly() {
            assertThat(hiddenAngel.renderPublic()).isEqualTo("a face-down permanent");
            assertThat(GameText.ObjectRef.visible(angel).renderPublic()).isEqualTo("Exalted Angel");
        }

        @Test
        @DisplayName("A reference with its own label, such as a stack entry's description, reads as that label")
        void ownLabelIsReadByPlayerWhoMayLook() {
            GameText description = GameText.of(new GameText.ObjectRef(angel, "Exalted Angel's ability",
                    "an ability of a face-down card", Set.of(CONTROLLER)));

            assertThat(description.renderFor(CONTROLLER)).isEqualTo("Exalted Angel's ability");
            assertThat(description.renderFor(OPPONENT)).isEqualTo("an ability of a face-down card");
        }
    }

    @Nested
    @DisplayName("Whether every player reads a text alike")
    class SameForEveryone {

        @Test
        @DisplayName("Text naming a hidden object reads differently to different players")
        void hiddenReferenceIsNotSameForEveryone() {
            assertThat(redirect.isSameForEveryone()).isFalse();
        }

        @Test
        @DisplayName("Plain text and text naming only face-up objects read alike to everyone")
        void plainAndVisibleTextIsSameForEveryone() {
            assertThat(GameText.plain("Choose a color.").isSameForEveryone()).isTrue();
            assertThat(GameText.of(GameText.ObjectRef.visible(angel), " attacks").isSameForEveryone()).isTrue();
            assertThat(GameText.empty().isSameForEveryone()).isTrue();
        }
    }

    @Nested
    @DisplayName("Rendering a visible reference")
    class VisibleReference {

        @Test
        @DisplayName("Every player, and nobody in particular, reads a face-up object's name")
        void faceUpObjectIsNamedToEveryone() {
            GameText text = GameText.builder().text("Bid life for control of ")
                    .ref(GameText.ObjectRef.visible(angel)).build();

            assertThat(text.renderFor(CONTROLLER)).isEqualTo("Bid life for control of Exalted Angel");
            assertThat(text.renderFor(OPPONENT)).isEqualTo("Bid life for control of Exalted Angel");
            assertThat(text.renderPublic()).isEqualTo("Bid life for control of Exalted Angel");
        }

        @Test
        @DisplayName("A card with no name is described rather than named")
        void namelessCardIsDescribed() {
            Card nameless = new Card();

            assertThat(GameText.of(GameText.ObjectRef.visible(nameless)).renderPublic())
                    .isEqualTo(Permanent.NAMELESS_PERMANENT);
        }
    }

    @Nested
    @DisplayName("Building")
    class Building {

        @Test
        @DisplayName("Plain text reads the same to everyone")
        void plainTextIsTheSameForEveryone() {
            GameText text = GameText.plain("Choose a color.");

            assertThat(text.renderFor(CONTROLLER)).isEqualTo("Choose a color.");
            assertThat(text.renderPublic()).isEqualTo("Choose a color.");
        }

        @Test
        @DisplayName("Appending a text keeps its references, and empty text adds no part")
        void appendKeepsReferences() {
            GameText text = GameText.builder().text("").append(redirect).text("").build();

            assertThat(text.segments()).isEqualTo(redirect.segments());
            assertThat(text.renderFor(CONTROLLER)).isEqualTo(redirect.renderFor(CONTROLLER));
        }

        @Test
        @DisplayName("Joining references separates them and names each one only to who may look at it")
        void joinSeparatesReferences() {
            GameText text = GameText.join(List.of(hiddenAngel, GameText.ObjectRef.visible(card("Grizzly Bears"))),
                    ", ", "empty");

            assertThat(text.renderFor(CONTROLLER)).isEqualTo("Exalted Angel, Grizzly Bears");
            assertThat(text.renderFor(OPPONENT)).isEqualTo("a face-down permanent, Grizzly Bears");
        }

        @Test
        @DisplayName("A reference followed by text names the object only to who may look at it")
        void referenceFollowedByText() {
            GameText text = GameText.of(hiddenAngel, " has shroud");

            assertThat(text.renderFor(CONTROLLER)).isEqualTo("Exalted Angel has shroud");
            assertThat(text.renderPublic()).isEqualTo("a face-down permanent has shroud");
        }

        @Test
        @DisplayName("Joining no references reads as the text given for none")
        void joinOfNothingReadsAsTheEmptyText() {
            assertThat(GameText.join(List.of(), ", ", "empty").renderPublic()).isEqualTo("empty");
        }

        @Test
        @DisplayName("A built text can't be changed afterwards")
        void segmentsAreImmutable() {
            assertThatThrownBy(() -> redirect.segments().add(new GameText.Plain("!")))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }
}
