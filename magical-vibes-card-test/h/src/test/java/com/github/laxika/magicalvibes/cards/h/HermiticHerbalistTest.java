package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.a.AirbendingLesson;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HermiticHerbalist.class, AirbendingLesson.class})
class HermiticHerbalistTest extends BaseCardTest {

    @Test
    @DisplayName("The first ability adds one mana of the chosen color")
    void firstAbilityAddsAnyColorMana() {
        addReadyHerbalist();

        harness.activateAbility(player1, 0, null, null);
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The second ability adds two Lesson-only mana in any combination of colors")
    void secondAbilityAddsLessonOnlyManaInAnyCombination() {
        addReadyHerbalist();

        harness.activateAbility(player1, 0, 1, null, null);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);

        harness.handleListChoice(player1, "WHITE");
        harness.handleListChoice(player1, "BLUE");

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.WHITE)).isZero();
        assertThat(pool.get(ManaColor.BLUE)).isZero();
        assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.SubtypeSpellOnly m && m.subtypes().contains(CardSubtype.LESSON), ManaColor.WHITE)).isEqualTo(1);
        assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.SubtypeSpellOnly m && m.subtypes().contains(CardSubtype.LESSON), ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Lesson-only mana can cast a Lesson spell")
    void lessonOnlyManaCanCastLessonSpell() {
        addReadyHerbalist();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "WHITE");
        harness.handleListChoice(player1, "WHITE");
        harness.addMana(player1, ManaColor.WHITE, 1);

        Permanent target = harness.addToBattlefieldAndReturn(player1, new HermiticHerbalist());
        harness.setHand(player1, List.of(new AirbendingLesson()));
        harness.castInstant(player1, 0, target.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId())
                .getRestrictedManaTotal(r -> r instanceof ManaRestriction.SubtypeSpellOnly m && m.subtypes().contains(CardSubtype.LESSON))).isZero();
    }

    @Test
    @DisplayName("Lesson-only mana cannot cast a non-Lesson spell")
    void lessonOnlyManaCannotCastNonLessonSpell() {
        addReadyHerbalist();
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.SubtypeSpellOnly(Set.of(CardSubtype.LESSON)).applyTo(pool, ManaColor.GREEN, 1);
        new ManaRestriction.SubtypeSpellOnly(Set.of(CardSubtype.LESSON)).applyTo(pool, ManaColor.BLUE, 1);
        harness.setHand(player1, List.of(new HermiticHerbalist()));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(pool.getRestrictedManaTotal(r -> r instanceof ManaRestriction.SubtypeSpellOnly m && m.subtypes().contains(CardSubtype.LESSON))).isEqualTo(2);
    }

    @Test
    void firstAbilityManaCanCastNonLessonSpell() {
        addReadyHerbalist();
        harness.activateAbility(player1, 0, null, null);
        harness.handleListChoice(player1, "BLUE");
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.setHand(player1, List.of(new HermiticHerbalist()));

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
    }

    @Test
    void producedLessonManaCannotCastNonLessonSpell() {
        addReadyHerbalist();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "BLUE");
        harness.setHand(player1, List.of(new HermiticHerbalist()));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId())
                .getRestrictedManaTotal(r -> r instanceof ManaRestriction.SubtypeSpellOnly m && m.subtypes().contains(CardSubtype.LESSON))).isEqualTo(2);
    }

    @Test
    void bothAbilitiesRequireCreatureToBeReady() {
        harness.addToBattlefield(player1, new HermiticHerbalist());

        for (int abilityIndex = 0; abilityIndex < 2; abilityIndex++) {
            int index = abilityIndex;
            assertThatThrownBy(() -> harness.activateAbility(player1, 0, index, null, null))
                    .isInstanceOf(IllegalStateException.class);
        }
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void eitherAbilityTapsHerbalistAndPreventsActivatingTheOther() {
        Permanent first = addCreatureReady(player1, new HermiticHerbalist());
        Permanent second = addCreatureReady(player1, new HermiticHerbalist());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "GREEN");
        assertThat(first.isTapped()).isTrue();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.activateAbility(player1, 1, 1, null, null);
        harness.handleListChoice(player1, "BLUE");
        harness.handleListChoice(player1, "BLUE");
        assertThat(second.isTapped()).isTrue();
        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    private void addReadyHerbalist() {
        addCreatureReady(player1, new HermiticHerbalist());
    }
}
