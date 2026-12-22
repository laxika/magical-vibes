package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BlackWaltzNo3;
import com.github.laxika.magicalvibes.cards.d.DemonOfDeathsGate;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MistformUltimus;
import com.github.laxika.magicalvibes.cards.s.ShinraReinforcements;
import com.github.laxika.magicalvibes.cards.w.WoodlandChangeling;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArdynTheUsurper.class, AdelineResplendentCathar.class, BlackWaltzNo3.class,
        DemonOfDeathsGate.class, Forest.class, GrizzlyBears.class, MistformUltimus.class,
        ShinraReinforcements.class, WoodlandChangeling.class})
class ArdynTheUsurperTest extends BaseCardTest {

    @Test
    @DisplayName("Only Demons you control have menace, lifelink and haste")
    void givesDemonsMenaceLifelinkAndHaste() {
        harness.addToBattlefield(player1, new ArdynTheUsurper());
        Permanent demon = harness.addToBattlefieldAndReturn(player1, new DemonOfDeathsGate());
        Permanent nonDemon = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentDemon = harness.addToBattlefieldAndReturn(player2, new DemonOfDeathsGate());

        assertThat(gqs.hasKeyword(gd, demon, Keyword.MENACE)).isTrue();
        assertThat(gqs.hasKeyword(gd, demon, Keyword.LIFELINK)).isTrue();
        assertThat(gqs.hasKeyword(gd, demon, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, nonDemon, Keyword.MENACE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentDemon, Keyword.MENACE)).isFalse();
    }

    @Test
    @DisplayName("At combat, exiles a creature card from any graveyard and creates a 5/5 black Demon copy")
    void beginningOfCombatCreatesBlackFiveFiveDemonCopyFromAnyGraveyard() {
        GrizzlyBears bears = new GrizzlyBears();
        Forest forest = new Forest();
        harness.setGraveyard(player2, new ArrayList<>(List.of(bears, forest)));
        harness.addToBattlefield(player1, new ArdynTheUsurper());

        advanceToCombat(player1);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(bears.getId());

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(token.getCard().getPower()).isEqualTo(5);
        assertThat(token.getCard().getToughness()).isEqualTo(5);
        assertThat(token.getCard().getColor()).isEqualTo(CardColor.BLACK);
        assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.DEMON);
        assertThat(gqs.hasKeyword(gd, token, Keyword.MENACE)).isTrue();
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(bears);
        harness.assertInGraveyard(player2, "Forest");
    }

    @Test
    @DisplayName("Doesn't trigger at the beginning of combat on an opponent's turn")
    void doesNotTriggerOnOpponentCombat() {
        harness.setGraveyard(player2, new ArrayList<>(List.of(new GrizzlyBears())));
        harness.addToBattlefield(player1, new ArdynTheUsurper());

        advanceToCombat(player2);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Can choose no target even when a creature card is available")
    void canChooseNoTargetEvenWhenCreatureCardsAreAvailable() {
        BlackWaltzNo3 creature = new BlackWaltzNo3();
        harness.setGraveyard(player1, List.of(creature));
        harness.addToBattlefield(player1, new ArdynTheUsurper());

        advanceToCombat(player1);
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Black Waltz No. 3");
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getCard().isToken());
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(creature);
    }

    @Test
    @DisplayName("Triggers without a target and creates nothing when graveyards are empty")
    void triggersWithoutTargetsWhenGraveyardsAreEmpty() {
        harness.setGraveyard(player1, List.of());
        harness.setGraveyard(player2, List.of());
        harness.addToBattlefield(player1, new ArdynTheUsurper());

        advanceToCombat(player1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getCard().isToken());
    }

    @Test
    @DisplayName("Can copy a creature card from your own graveyard, and the token keeps its keywords")
    void copiesOwnGraveyardCreatureAndPreservesItsKeywords() {
        BlackWaltzNo3 creature = new BlackWaltzNo3();
        harness.setGraveyard(player1, List.of(creature));
        harness.addToBattlefield(player1, new ArdynTheUsurper());

        advanceToCombat(player1);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken()).findFirst().orElseThrow();
        assertThat(token.getCard().getColors()).containsExactly(CardColor.BLACK);
        assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.DEMON);
        assertThat(gqs.hasKeyword(gd, token, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, token, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.hasKeyword(gd, token, Keyword.MENACE)).isTrue();
        assertThat(gqs.hasKeyword(gd, token, Keyword.LIFELINK)).isTrue();
        assertThat(gqs.hasKeyword(gd, token, Keyword.HASTE)).isTrue();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(creature);
    }

    @Test
    @DisplayName("Creates no token when the target left the graveyard before resolution")
    void createsNoTokenWhenTargetLeavesGraveyardBeforeResolution() {
        BlackWaltzNo3 creature = new BlackWaltzNo3();
        harness.setGraveyard(player2, List.of(creature));
        harness.addToBattlefield(player1, new ArdynTheUsurper());

        advanceToCombat(player1);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.setGraveyard(player2, List.of());
        harness.setHand(player2, List.of(creature));
        harness.passBothPriorities();

        harness.assertInHand(player2, "Black Waltz No. 3");
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getCard().isToken());
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(creature);
    }

    @Test
    @DisplayName("Still creates the token after Ardyn left, but the token doesn't get Ardyn's keywords")
    void resolvesAfterArdynLeavesButTokenDoesNotReceiveHisKeywords() {
        BlackWaltzNo3 creature = new BlackWaltzNo3();
        harness.setGraveyard(player2, List.of(creature));
        harness.addToBattlefield(player1, new ArdynTheUsurper());

        advanceToCombat(player1);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.passBothPriorities();

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken()).findFirst().orElseThrow();
        assertThat(gqs.hasKeyword(gd, token, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, token, Keyword.MENACE)).isFalse();
        assertThat(gqs.hasKeyword(gd, token, Keyword.LIFELINK)).isFalse();
        assertThat(gqs.hasKeyword(gd, token, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("The token is 5/5 and doesn't copy an ability that defines its power")
    void doesNotCopyPowerDefiningAbilityWhenCreatingFiveFiveToken() {
        AdelineResplendentCathar creature = new AdelineResplendentCathar();
        harness.setGraveyard(player2, List.of(creature));
        harness.addToBattlefield(player1, new ArdynTheUsurper());

        advanceToCombat(player1);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken()).findFirst().orElseThrow();
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, token, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("The token's Demon type replaces every creature type of a copied changeling")
    void tokenCopyingChangelingIsOnlyADemon() {
        Permanent token = copyWithStarscourge(new WoodlandChangeling());

        assertThat(gqs.hasKeyword(gd, token, Keyword.CHANGELING)).isFalse();
        assertThat(gqs.getEffectiveSubtypes(gd, token)).containsExactly(CardSubtype.DEMON);
    }

    @Test
    @DisplayName("The token doesn't copy an \"is every creature type\" ability, so it is only a Demon")
    void tokenCopyingMistformUltimusIsOnlyADemon() {
        Permanent token = copyWithStarscourge(new MistformUltimus());

        assertThat(gqs.getEffectiveSubtypes(gd, token)).containsExactly(CardSubtype.DEMON);
    }

    @Test
    @DisplayName("The enters ability of the copied card triggers when the token is created")
    void copiedEntersAbilityTriggers() {
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
        harness.setLife(player1, 20);

        copyWithStarscourge(new ShinraReinforcements());
        resolveAllTriggers();

        harness.assertLife(player1, 23);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A targeted card that left the graveyard and came back isn't exiled or copied")
    void doesNotCopyTargetThatLeftTheGraveyardAndCameBack() {
        ShinraReinforcements creature = new ShinraReinforcements();
        harness.setGraveyard(player2, List.of(creature));
        harness.addToBattlefield(player1, new ArdynTheUsurper());

        advanceToCombat(player1);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        gd.markGraveyardExit(creature.getId());
        gd.markGraveyardEntry(creature);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(creature);
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getCard().isToken());
    }

    /** Resolves Ardyn's combat ability targeting {@code creature} in player2's graveyard and returns the token. */
    private Permanent copyWithStarscourge(Card creature) {
        harness.setGraveyard(player2, List.of(creature));
        harness.addToBattlefield(player1, new ArdynTheUsurper());

        advanceToCombat(player1);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();

        return findPermanent(player1, creature.getName());
    }

    private void advanceToCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(TurnStep.BEGINNING_OF_COMBAT);
    }
}
