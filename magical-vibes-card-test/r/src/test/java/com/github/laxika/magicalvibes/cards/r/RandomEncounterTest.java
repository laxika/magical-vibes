package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RandomEncounter.class, GrizzlyBears.class, Forest.class, LeylineOfTheVoid.class})
class RandomEncounterTest extends BaseCardTest {

    @Test
    @DisplayName("Shuffles, mills four, and returns every milled creature with haste")
    void millsCreaturesAndReturnsThemAtNextEndStep() {
        Card firstCreature = new GrizzlyBears();
        Card secondCreature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(firstCreature, new Forest(), secondCreature, new Forest()));
        harness.setHand(player1, List.of(new RandomEncounter()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactlyInAnyOrder(firstCreature.getId(), secondCreature.getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .allMatch(permanent -> PermanentGrants.keywordsOf(gd, permanent).contains(Keyword.HASTE));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .contains("Forest", "Forest");

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(firstCreature.getId(), secondCreature.getId());
    }

    @Test
    @DisplayName("Does not put noncreature cards onto the battlefield")
    void leavesNoncreaturesInTheGraveyard() {
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of(new RandomEncounter()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .contains("Forest", "Forest", "Forest", "Forest");
    }

    @Test
    @DisplayName("Returns all reanimated creatures through one delayed trigger from the spell")
    void returnsCreaturesTogetherThroughOneSpellTrigger() {
        Card firstCreature = new GrizzlyBears();
        Card secondCreature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(firstCreature, secondCreature));
        harness.setHand(player1, List.of(new RandomEncounter()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castAndResolveSorcery(player1, 0, 0);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(RandomEncounter.class);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(firstCreature.getId(), secondCreature.getId());
    }

    @Test
    @DisplayName("Flashback reanimates milled creatures and exiles the spell")
    void flashbackReanimatesAndExilesSpell() {
        Card creature = new GrizzlyBears();
        Card spell = new RandomEncounter();
        harness.setLibrary(player1, List.of(creature));
        harness.setGraveyard(player1, List.of(spell));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castAndResolveFlashback(player1, 0, null);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactly(creature.getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .allMatch(permanent -> PermanentGrants.keywordsOf(gd, permanent).contains(Keyword.HASTE));
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(spell);
        assertThat(gd.findExiledCard(spell.getId())).isNotNull();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A milled creature a replacement exiled instead is still put onto the battlefield and returned")
    void reanimatesMilledCreaturesExiledByAReplacement() {
        harness.addToBattlefield(player2, new LeylineOfTheVoid());
        Card creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(creature, new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of(new RandomEncounter()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactly(creature.getId());
        assertThat(gd.findExiledCard(creature.getId())).isNull();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(creature.getId());
    }
}
