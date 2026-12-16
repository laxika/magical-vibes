package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.d.Desert;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({MarchFromVelisVel.class, Desert.class, Forest.class, GrizzlyBears.class, Clone.class})
class MarchFromVelisVelTest extends BaseCardTest {

    @Test
    @DisplayName("Each land you control of the chosen type becomes a hasty copy; other lands and an opponent's lands are left alone")
    void copiesControlledDesertsWithHasteAndLeavesOtherLandsAndOpponentsLandsAlone() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent desert = harness.addToBattlefieldAndReturn(player1, new Desert());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent opponentDesert = harness.addToBattlefieldAndReturn(player2, new Desert());

        castAndChooseDesert(target);

        assertThat(desert.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(gqs.hasKeyword(gd, desert, Keyword.HASTE)).isTrue();
        assertThat(desert.getCard().getPower()).isEqualTo(2);
        assertThat(desert.getCard().getToughness()).isEqualTo(2);
        assertThat(forest.getCard().getName()).isEqualTo("Forest");
        assertThat(opponentDesert.getCard().getName()).isEqualTo("Desert");
    }

    @Test
    @DisplayName("The copies and their haste end at end of turn")
    void copiesRevertAtCleanup() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent desert = harness.addToBattlefieldAndReturn(player1, new Desert());

        castAndChooseDesert(target);
        assertThat(desert.getCard().getName()).isEqualTo("Grizzly Bears");

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(desert.getCard().getName()).isEqualTo("Desert");
        assertThat(gqs.hasKeyword(gd, desert, Keyword.HASTE)).isFalse();
    }

    @Test
    @CardUsed({Humility.class})
    @DisplayName("The haste is granted after the copy, so an earlier Humility doesn't remove it (CR 613.7)")
    void hasteIsAGrantNewerThanAnEarlierHumility() {
        harness.addToBattlefield(player2, new Humility());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent desert = harness.addToBattlefieldAndReturn(player1, new Desert());

        castAndChooseDesert(target);

        assertThat(desert.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(gqs.hasKeyword(gd, desert, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Flashback copies the chosen lands and exiles the spell")
    void flashbackCopiesTheChosenLandsAndExilesTheSpell() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent desert = harness.addToBattlefieldAndReturn(player1, new Desert());
        harness.setGraveyard(player1, List.of(new MarchFromVelisVel()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveFlashback(player1, 0, target.getId());
        harness.handleListChoice(player1, "DESERT");

        assertThat(desert.getCard().getName()).isEqualTo("Grizzly Bears");
        harness.assertNotInGraveyard(player1, "March from Velis Vel");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("March from Velis Vel"));
    }

    @Test
    @DisplayName("Can't target a creature an opponent controls")
    void cannotTargetAnOpponentCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new MarchFromVelisVel()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        Permanent target = gd.playerBattlefields.get(player2.getId()).getFirst();
        assertThatThrownBy(() -> harness.castSorcery(player1, 0, target.getId()))
                .hasMessageContaining("creature you control");
    }

    @Test
    @DisplayName("The granted haste is no copiable value, so a later copy of a copied land doesn't have it (CR 707.2)")
    void laterCopiesDoNotInheritTheSeparatelyGrantedHaste() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent desert = harness.addToBattlefieldAndReturn(player1, new Desert());

        castAndChooseDesert(target);
        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, desert.getId());

        Permanent clone = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getName().equals("Clone"))
                .findFirst().orElseThrow();
        assertThat(clone.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(gqs.hasKeyword(gd, clone, Keyword.HASTE)).isFalse();
        assertThat(gqs.hasKeyword(gd, desert, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("A copied land keeps its counters and tapped status and gets none of the target's counters")
    void copyingPreservesLandCountersAndTappedStatusWithoutCopyingTargetCounters() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent desert = harness.addToBattlefieldAndReturn(player1, new Desert());
        desert.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        desert.tap();

        castAndChooseDesert(target);

        assertThat(desert.isTapped()).isTrue();
        assertThat(desert.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(desert.getCard().getPower()).isEqualTo(2);
        assertThat(desert.getCard().getToughness()).isEqualTo(2);
    }

    @Test
    @DisplayName("Choosing a type no land you control has changes nothing")
    void choosingATypeWithoutMatchingLandsDoesNothing() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());

        castAndChooseDesert(target);

        assertThat(forest.getCard().getName()).isEqualTo("Forest");
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isFalse();
        harness.assertInGraveyard(player1, "March from Velis Vel");
    }

    @Test
    @DisplayName("With its only target gone, no land becomes a copy")
    void losingTheOnlyTargetPreventsAnyLandFromBecomingACopy() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent desert = harness.addToBattlefieldAndReturn(player1, new Desert());
        harness.setHand(player1, List.of(new MarchFromVelisVel()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castSorcery(player1, 0, target.getId());
        gd.playerBattlefields.get(player1.getId()).remove(target);

        harness.passBothPriorities();

        assertThat(desert.getCard().getName()).isEqualTo("Desert");
        harness.assertInGraveyard(player1, "March from Velis Vel");
    }

    @Test
    @DisplayName("Offers only nonbasic land types")
    void offersOnlyNonbasicLandTypes() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new MarchFromVelisVel()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player1, 0, target.getId());

        var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.context()).isInstanceOf(ChoiceContext.SpellNonbasicLandTypeChoice.class);
        assertThat(choice.options()).contains("DESERT", "GATE", "LAIR")
                .doesNotContain("PLAINS", "ISLAND", "SWAMP", "MOUNTAIN", "FOREST");
    }

    @Test
    @DisplayName("The lands copy what a copying target copied (its copiable values)")
    void landsCopyWhatACopyingTargetCopied() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent desert = harness.addToBattlefieldAndReturn(player1, new Desert());
        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        Permanent clone = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getName().equals("Clone"))
                .findFirst().orElseThrow();

        castAndChooseDesert(clone);

        assertThat(desert.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(gqs.hasKeyword(gd, desert, Keyword.HASTE)).isTrue();
    }

    private void castAndChooseDesert(Permanent target) {
        harness.setHand(player1, List.of(new MarchFromVelisVel()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, target.getId());
        harness.handleListChoice(player1, "DESERT");
    }
}
