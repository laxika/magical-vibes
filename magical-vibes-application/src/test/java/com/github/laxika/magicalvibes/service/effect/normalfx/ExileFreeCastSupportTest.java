package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.f.FlamescrollCelebrant;
import com.github.laxika.magicalvibes.cards.l.LovestruckBeast;
import com.github.laxika.magicalvibes.cards.r.ReidaneGodOfTheWorthy;
import com.github.laxika.magicalvibes.cards.v.ValakutAwakening;
import com.github.laxika.magicalvibes.cards.v.ValentinDeanOfTheVein;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ExileFreeCastSupportTest {

    @Nested
    @DisplayName("Whether a free cast picks a modal double-faced card's face before anything else")
    class CastsModalBackFaceWithoutMode {

        @Test
        @DisplayName("A modal double-faced card with a spell back face and no face-choice mode picks its face first")
        void spellBackFaceWithoutModePicksFaceFirst() {
            assertThat(ExileFreeCastSupport.castsModalBackFaceWithoutMode(new ReidaneGodOfTheWorthy())).isTrue();
            assertThat(ExileFreeCastSupport.castsModalBackFaceWithoutMode(new ValentinDeanOfTheVein())).isTrue();
        }

        @Test
        @DisplayName("A modal double-faced card whose spell chooses its face as a mode doesn't")
        void faceChoiceModeChoosesTheFace() {
            assertThat(ExileFreeCastSupport.castsModalBackFaceWithoutMode(new FlamescrollCelebrant())).isFalse();
        }

        @Test
        @DisplayName("A modal double-faced card whose back face is a land doesn't")
        void landBackFaceIsNotCast() {
            assertThat(ExileFreeCastSupport.castsModalBackFaceWithoutMode(new ValakutAwakening())).isFalse();
        }

        @Test
        @DisplayName("An adventurer card isn't a modal double-faced card")
        void adventurerCardIsNotModalDoubleFaced() {
            assertThat(ExileFreeCastSupport.castsModalBackFaceWithoutMode(new LovestruckBeast())).isFalse();
        }
    }

    @Nested
    @DisplayName("The spell faces a mana-value-limited cast may choose")
    class SpellFaces {

        private final GameData gameData = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "owner");

        @Test
        @DisplayName("A modal double-faced card offers only its back face when only that face fits the limit")
        void onlyTheBackFaceFitsTheLimit() {
            Card card = modalDoubleFaced(face("Front", CardType.CREATURE, "{6}{U}{U}"),
                    face("Back", CardType.SORCERY, "{2}{G}{G}"));

            assertThat(ExileFreeCastSupport.spellFaces(gameData, card, 4, null))
                    .containsExactly(Map.entry("Cast Back", 1));
        }

        @Test
        @DisplayName("An adventurer card offers both faces when no card type is required")
        void bothAdventurerFacesWithoutTypeLimit() {
            Card card = adventurer(face("Knight", CardType.CREATURE, "{1}{R}"), face("Rush", CardType.INSTANT, "{R}"));

            assertThat(ExileFreeCastSupport.spellFaces(gameData, card, 2, Set.of()))
                    .containsExactly(Map.entry("Cast Knight", 0), Map.entry("Cast Rush", 1));
        }

        @Test
        @DisplayName("An adventurer card offers only its Adventure when only that face has the required type")
        void onlyTheInstantAdventureHasTheType() {
            Card card = adventurer(face("Knight", CardType.CREATURE, "{1}{R}"), face("Rush", CardType.INSTANT, "{R}"));

            assertThat(ExileFreeCastSupport.spellFaces(gameData, card, 2, Set.of(CardType.INSTANT)))
                    .containsExactly(Map.entry("Cast Rush", 1));
        }

        @Test
        @DisplayName("A modal double-faced card offers only its back face when only that face has the required type")
        void onlyTheInstantBackFaceHasTheType() {
            Card card = modalDoubleFaced(face("Front", CardType.CREATURE, "{1}{R}"),
                    face("Back", CardType.INSTANT, "{W}{W}"));

            assertThat(ExileFreeCastSupport.spellFaces(gameData, card, 2, Set.of(CardType.INSTANT)))
                    .containsExactly(Map.entry("Cast Back", 1));
        }

        @Test
        @DisplayName("A card with no face of the required type offers nothing")
        void noFaceHasTheType() {
            Card card = modalDoubleFaced(face("Front", CardType.CREATURE, "{B}"),
                    face("Back", CardType.CREATURE, "{2}{G}{G}"));

            assertThat(ExileFreeCastSupport.spellFaces(gameData, card, 4, Set.of(CardType.INSTANT))).isEmpty();
        }

        private static Card face(String name, CardType type, String manaCost) {
            Card card = new Card();
            card.setName(name);
            card.setType(type);
            card.setManaCost(manaCost);
            return card;
        }

        private static Card modalDoubleFaced(Card front, Card back) {
            front.setBackFaceCard(back);
            front.setModalDoubleFaced(true);
            return front;
        }

        private static Card adventurer(Card creature, Card adventure) {
            creature.setBackFaceCard(adventure);
            creature.addCastingOption(new AdventureCast(adventure.getManaCost()));
            return creature;
        }
    }
}
