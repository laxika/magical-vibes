package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.p.PullFromEternity;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.w.WildGooseChase;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AlbiorixGooseTyrant.class, WildGooseChase.class, Forest.class, Clone.class, PullFromEternity.class,
        Unsummon.class})
class AlbiorixGooseTyrantTest extends BaseCardTest {

    @Test
    @DisplayName("Wild Goose Chase draws two, discards two and creates a Food, then goes to exile")
    void adventureDrawsTwoDiscardsTwoAndCreatesFood() {
        AlbiorixGooseTyrant card = new AlbiorixGooseTyrant();
        harness.setHand(player1, List.of(card));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAdventure(player1, 0, List.of());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Food");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
    }

    @Test
    @DisplayName("Sacrificing a token boosts Albiorix on the battlefield")
    void sacrificingATokenBoostsAlbiorixOnTheBattlefield() {
        AlbiorixGooseTyrant card = castAdventureAndCreatureFace();
        Permanent albiorix = findPermanent(player1, "Albiorix, Goose Tyrant");
        assertThat(gqs.getEffectivePower(gd, albiorix)).isEqualTo(3);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, albiorix)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, albiorix)).isEqualTo(4);
        assertThat(gd.findExiledCard(card.getId())).isNull();
    }

    @Test
    @DisplayName("Sacrificing a token boosts Albiorix in exile, and it keeps the boost when cast")
    void sacrificingATokenWhileAlbiorixIsExiledBoostsItsCreatureFace() {
        AlbiorixGooseTyrant card = new AlbiorixGooseTyrant();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAdventure(player1, 0, List.of());
        resolveAdventureDiscard();

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castFromExile(player1, card.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        var albiorix = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Albiorix, Goose Tyrant"))
                .findFirst()
                .orElseThrow();
        assertThat(gqs.getEffectivePower(gd, albiorix)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, albiorix)).isEqualTo(4);
    }

    @Test
    @DisplayName("Sacrificing a nontoken permanent doesn't boost Albiorix on the battlefield or in exile")
    void sacrificingANontokenDoesNotTrigger() {
        Permanent albiorix = harness.addToBattlefieldAndReturn(player1, new AlbiorixGooseTyrant());
        AlbiorixGooseTyrant exiled = new AlbiorixGooseTyrant();
        harness.setExile(player1, List.of(exiled));
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());

        harness.sacrifice(forest);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Forest");
        assertPowerAndToughness(albiorix, 3);
        assertThat(gd.perpetualCardPowerToughnessModifiers).doesNotContainKey(exiled.getId());
    }

    @Test
    @DisplayName("An opponent sacrificing a token boosts only that opponent's Albiorix")
    void opponentSacrificingATokenBoostsOnlyTheirAlbiorix() {
        Permanent albiorix = harness.addToBattlefieldAndReturn(player1, new AlbiorixGooseTyrant());
        AlbiorixGooseTyrant exiled = new AlbiorixGooseTyrant();
        harness.setExile(player1, List.of(exiled));
        AlbiorixGooseTyrant opponentsCard = new AlbiorixGooseTyrant();
        castAdventure(player2, opponentsCard);

        sacrificeFood(player2);
        resolveAllTriggers();

        assertPowerAndToughness(albiorix, 3);
        assertThat(gd.perpetualCardPowerToughnessModifiers).doesNotContainKey(exiled.getId());
        assertThat(gd.perpetualCardPowerToughnessModifiers.get(opponentsCard.getId()).power()).isEqualTo(1);
        assertThat(gd.perpetualCardPowerToughnessModifiers.get(opponentsCard.getId()).toughness()).isEqualTo(1);
    }

    @Test
    @DisplayName("The perpetual boost stays on Albiorix after it returns to hand and is cast again")
    void perpetualBoostSurvivesReturningToHand() {
        AlbiorixGooseTyrant card = castAdventureAndCreatureFace();
        sacrificeFood(player1);
        resolveAllTriggers();
        Permanent albiorix = findPermanent(player1, "Albiorix, Goose Tyrant");
        assertPowerAndToughness(albiorix, 4);

        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, albiorix.getId());
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(card);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertPowerAndToughness(findPermanent(player1, "Albiorix, Goose Tyrant"), 4);
    }

    @Test
    @DisplayName("A creature that copied Albiorix boosts itself and not the original")
    void copyBoostsItself() {
        Permanent original = harness.addToBattlefieldAndReturn(player2, new AlbiorixGooseTyrant());
        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());
        Permanent copy = findPermanent(player1, "Albiorix, Goose Tyrant");
        castAdventure(player1, new AlbiorixGooseTyrant());

        sacrificeFood(player1);
        resolveAllTriggers();

        assertPowerAndToughness(copy, 4);
        assertPowerAndToughness(original, 3);
    }

    @Test
    @DisplayName("Ward counters an opponent's spell that targets Albiorix when they can't pay {1}")
    void wardCountersAnOpponentsSpell() {
        Permanent albiorix = harness.addToBattlefieldAndReturn(player1, new AlbiorixGooseTyrant());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstant(player2, 0, albiorix.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Albiorix, Goose Tyrant");
        harness.assertInGraveyard(player2, "Unsummon");
    }

    @Test
    @DisplayName("The exile trigger doesn't boost Albiorix if it left exile before the ability resolved")
    void exileTriggerDoesNothingAfterTheCardLeavesExile() {
        AlbiorixGooseTyrant card = new AlbiorixGooseTyrant();
        castAdventure(player1, card);
        harness.setHand(player2, List.of(new PullFromEternity()));
        harness.addMana(player2, ManaColor.WHITE, 1);

        sacrificeFood(player1);
        assertThat(gd.stack).as("the Food ability and Albiorix's trigger").hasSize(2);
        harness.castAndResolveInstant(player2, 0, card.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        resolveAllTriggers();

        harness.setGraveyard(player1, List.of());
        assertPowerAndToughness(harness.enterBattlefieldAndReturn(player1, card), 3);
    }

    private void castAdventure(Player player, AlbiorixGooseTyrant card) {
        harness.setHand(player, List.of(card));
        harness.setLibrary(player, List.of(new Forest(), new Forest()));
        harness.addMana(player, ManaColor.GREEN, 1);
        harness.addMana(player, ManaColor.BLUE, 1);
        harness.castAdventure(player, 0, List.of());
        harness.passBothPriorities();
        harness.handleCardChosen(player, 0);
        harness.handleCardChosen(player, 0);
        harness.assertOnBattlefield(player, "Food");
    }

    private void sacrificeFood(Player player) {
        harness.addMana(player, ManaColor.COLORLESS, 2);
        harness.activateAbilityOfPermanent(player, findPermanent(player, "Food"), 0, null, null);
    }

    private void assertPowerAndToughness(Permanent permanent, int expected) {
        assertThat(gqs.getEffectivePower(gd, permanent)).isEqualTo(expected);
        assertThat(gqs.getEffectiveToughness(gd, permanent)).isEqualTo(expected);
    }

    private AlbiorixGooseTyrant castAdventureAndCreatureFace() {
        AlbiorixGooseTyrant card = new AlbiorixGooseTyrant();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAdventure(player1, 0, List.of());
        resolveAdventureDiscard();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castFromExile(player1, card.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        return card;
    }

    private void resolveAdventureDiscard() {
        resolveAllTriggers();
        while (gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class) != null) {
            harness.handleCardChosen(player1, 0);
        }
        resolveAllTriggers();
    }
}
