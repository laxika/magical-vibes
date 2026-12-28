package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CanyonCrawler;
import com.github.laxika.magicalvibes.cards.i.IrenicussVileDuplication;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.k.KyoshiBattleFan;
import com.github.laxika.magicalvibes.cards.o.OtterPenguin;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AppaLoyalSkyBison.class, OtterPenguin.class, Island.class, KyoshiBattleFan.class, CanyonCrawler.class,
        IrenicussVileDuplication.class, AirbendingLesson.class})
class AppaLoyalSkyBisonTest extends BaseCardTest {

    @Test
    @DisplayName("The flying mode grants flying to a creature you control until end of turn")
    void flyingModeGrantsFlyingUntilEndOfTurn() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new OtterPenguin());

        castAppa(0, creature.getId());
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("The airbend mode exiles another nonland permanent you control")
    void airbendModeExilesAnotherOwnNonlandPermanent() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new OtterPenguin());

        castAppa(1, creature.getId());
        resolveAllTriggers();

        assertThat(gd.findExiledCard(creature.getOriginalCard().getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, creature.getOriginalCard().getId()))
                .isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("The attack trigger airbend mode targets another own nonland permanent")
    void attackTriggerRestrictsTargetsByMode() {
        Permanent appa = addCreatureReady(player1, new AppaLoyalSkyBison());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new OtterPenguin());
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "Airbend another target nonland permanent you control");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(creature.getId())
                .doesNotContain(appa.getId(), island.getId());

        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();
        assertThat(gd.findExiledCard(creature.getOriginalCard().getId())).isNotNull();
    }

    @Test
    @DisplayName("Entering without being cast allows choosing airbend and excludes lands")
    void enteringWithoutBeingCastAllowsChoosingAirbend() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new OtterPenguin());
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());

        Permanent appa = harness.enterBattlefieldAndReturn(player1, new AppaLoyalSkyBison());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "Airbend another target nonland permanent you control");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(creature.getId())
                .doesNotContain(appa.getId(), island.getId());
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.findExiledCard(creature.getOriginalCard().getId())).isNotNull();
    }

    @Test
    @DisplayName("An attack chooses its mode and target before either player passes priority")
    void attackChoosesModeAndTargetBeforePriority() {
        addCreatureReady(player1, new AppaLoyalSkyBison());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new OtterPenguin());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new OtterPenguin());
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());

        declareAttackers(List.of(0));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "Target creature you control gains flying until end of turn");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(creature.getId())
                .doesNotContain(opponentCreature.getId(), island.getId());
        harness.handlePermanentChosen(player1, creature.getId());
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("The owner can cast an airbent creature for two generic mana")
    void airbentCreatureCanBeCastForTwoGenericMana() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new OtterPenguin());
        java.util.UUID cardId = creature.getOriginalCard().getId();

        castAppa(1, creature.getId());
        resolveAllTriggers();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castFromExile(player1, cardId);
        resolveAllTriggers();

        assertThat(gd.findExiledCard(cardId)).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getOriginalCard().getId().equals(cardId));
    }

    @Test
    @DisplayName("The flying mode accepts Appa itself as its creature target")
    void flyingModeCanTargetAppa() {
        Permanent appa = addCreatureReady(player1, new AppaLoyalSkyBison());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Target creature you control gains flying until end of turn");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(appa.getId());

        harness.handlePermanentChosen(player1, appa.getId());
        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, appa, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("The airbend mode does not target Appa itself")
    void airbendRejectsSourceTarget() {
        Permanent appa = addCreatureReady(player1, new AppaLoyalSkyBison());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new OtterPenguin());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Airbend another target nonland permanent you control");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(creature.getId())
                .doesNotContain(appa.getId());
    }

    @Test
    @DisplayName("The airbend mode can't be chosen without another nonland permanent you control")
    void airbendModeIsNotOfferedWithoutLegalTarget() {
        Permanent appa = addCreatureReady(player1, new AppaLoyalSkyBison());
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player2, new OtterPenguin());

        declareAttackers(List.of(0));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Target creature you control gains flying until end of turn");
        harness.handleListChoice(player1, "Target creature you control gains flying until end of turn");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(appa.getId());
    }

    @Test
    @DisplayName("The airbend mode can exile a noncreature artifact you control but not one an opponent controls")
    void airbendModeTargetsOwnNoncreaturePermanent() {
        addCreatureReady(player1, new AppaLoyalSkyBison());
        Permanent fan = harness.addToBattlefieldAndReturn(player1, new KyoshiBattleFan());
        Permanent opponentFan = harness.addToBattlefieldAndReturn(player2, new KyoshiBattleFan());

        declareAttackers(List.of(0));
        harness.handleListChoice(player1, "Airbend another target nonland permanent you control");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(fan.getId())
                .doesNotContain(opponentFan.getId());
        harness.handlePermanentChosen(player1, fan.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Kyoshi Battle Fan");
        assertThat(gd.findExiledCard(fan.getOriginalCard().getId())).isNotNull();
    }

    @Test
    @DisplayName("Airbending a creature you control but don't own lets its owner cast it")
    void airbentStolenCreatureCanBeCastByItsOwner() {
        OtterPenguin card = new OtterPenguin();
        card.setOwnerId(player2.getId());
        Permanent stolen = harness.addToBattlefieldAndReturn(player1, card);

        castAppa(1, stolen.getId());
        resolveAllTriggers();

        assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player2.getId());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castFromExile(player2, card.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Otter-Penguin");
        harness.assertNotOnBattlefield(player1, "Otter-Penguin");
    }

    @Test
    @DisplayName("An airbent token ceases to exist")
    void airbentTokenCeasesToExist() {
        harness.enterBattlefieldAndReturn(player1, new CanyonCrawler());
        resolveAllTriggers();
        Permanent food = findPermanent(player1, "Food");

        castAppa(1, food.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Food");
        assertThat(gd.findExiledCard(food.getOriginalCard().getId())).isNull();
    }

    @Test
    @DisplayName("A nonlegendary token copy of Appa can airbend the original Appa but not itself")
    void tokenCopyCanAirbendOriginalAppa() {
        Permanent appa = addCreatureReady(player1, new AppaLoyalSkyBison());
        harness.setHand(player1, List.of(new IrenicussVileDuplication()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, appa.getId());
        Permanent token = findPermanents(player1, "Appa, Loyal Sky Bison").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst().orElseThrow();
        harness.handleListChoice(player1, "Airbend another target nonland permanent you control");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(appa.getId())
                .doesNotContain(token.getId());
        harness.handlePermanentChosen(player1, appa.getId());
        resolveAllTriggers();

        assertThat(gd.findExiledCard(appa.getOriginalCard().getId())).isNotNull();
        assertThat(findPermanents(player1, "Appa, Loyal Sky Bison")).containsExactly(token);
    }

    @Test
    @DisplayName("The ability still resolves after Appa is exiled in response")
    void abilityResolvesAfterAppaLeaves() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new OtterPenguin());
        Permanent appa = harness.enterBattlefieldAndReturn(player1, new AppaLoyalSkyBison());
        harness.passBothPriorities();
        harness.setHand(player2, List.of(new AirbendingLesson()));
        harness.setLibrary(player2, List.of(new Island()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.handleListChoice(player1, "Target creature you control gains flying until end of turn");
        harness.handlePermanentChosen(player1, creature.getId());

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, appa.getId());
        harness.assertNotOnBattlefield(player1, "Appa, Loyal Sky Bison");
        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();
    }

    private void castAppa(int mode, java.util.UUID targetId) {
        harness.setHand(player1, List.of(new AppaLoyalSkyBison()));
        addMana();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, mode == 0
                ? "Target creature you control gains flying until end of turn"
                : "Airbend another target nonland permanent you control");
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }
}
