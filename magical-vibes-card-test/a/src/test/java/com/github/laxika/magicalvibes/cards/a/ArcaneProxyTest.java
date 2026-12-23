package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.d.Disfigure;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlawanCephalidEmpress;
import com.github.laxika.magicalvibes.cards.o.Omniscience;
import com.github.laxika.magicalvibes.cards.s.SerraParagon;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcaneProxy.class, CounselOfTheSoratami.class, GrizzlyBears.class, Shock.class, Disfigure.class,
        LlawanCephalidEmpress.class, Omniscience.class, Clone.class, SerraParagon.class, FutureSight.class})
class ArcaneProxyTest extends BaseCardTest {

    @Test
    @DisplayName("Prototype cast uses the alternate characteristics")
    void prototypeCastUsesAlternateCharacteristics() {
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castPrototyped(player1, 0);
        harness.passBothPriorities();

        Permanent proxy = findPermanent(player1, "Arcane Proxy");
        assertThat(gqs.getEffectivePower(gd, proxy)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, proxy)).isEqualTo(1);
        assertThat(gqs.getEffectiveColors(gd, proxy)).containsExactly(CardColor.BLUE);
    }

    @Test
    @DisplayName("Prototype only chooses a spell whose mana value fits its power")
    void prototypeUsesPrototypePowerForGraveyardFilter() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(counsel, shock));
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castPrototyped(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice = gd.interaction.activeInteraction(
                PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(shock.getId());
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(counsel);
    }

    @Test
    @DisplayName("When cast normally, it exiles a spell and may cast a copy for free")
    void castsCopyOfGraveyardSpellForFree() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(counsel.getId()));

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Declining the copy leaves only the original card exiled")
    void decliningCopyLeavesOriginalExiled() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castPrototyped(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .filteredOn(card -> card.getName().equals("Shock"))
                .hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Does not choose a non-instant or non-sorcery card in the graveyard")
    void doesNotChooseCreatureCard() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bears);
    }

    @Test
    @DisplayName("A legal graveyard target is mandatory even when the copy will not be cast")
    void cannotDeclineGraveyardTarget() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(shock);
    }

    @Test
    @DisplayName("Entering without being cast does not trigger the graveyard ability")
    void enteringWithoutBeingCastDoesNotTrigger() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));

        harness.enterBattlefieldAndReturn(player1, new ArcaneProxy());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(shock);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Only the controller's graveyard supplies legal targets")
    void cannotTargetOpponentsGraveyard() {
        Shock ownShock = new Shock();
        Shock opposingShock = new Shock();
        harness.setGraveyard(player1, List.of(ownShock));
        harness.setGraveyard(player2, List.of(opposingShock));
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice = gd.interaction.activeInteraction(
                PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(ownShock.getId());
    }

    @Test
    @DisplayName("A target becomes illegal if the source's power drops below its mana value")
    void rechecksPowerWhenAbilityResolves() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));

        harness.setHand(player2, List.of(new Disfigure()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.castInstant(player2, 0, harness.getPermanentId(player1, "Arcane Proxy"));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(counsel);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The copied instant can choose a target and resolves without paying mana")
    void castsTargetedCopy() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castPrototyped(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(shock);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Removing the source does not stop the ability from using its last known power")
    void resolvesAfterSourceLeavesBattlefield() {
        Shock graveyardShock = new Shock();
        harness.setGraveyard(player1, List.of(graveyardShock));
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castPrototyped(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(graveyardShock.getId()));

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, harness.getPermanentId(player1, "Arcane Proxy"));
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Arcane Proxy");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotInGraveyard(player1, "Shock");
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(graveyardShock);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A ban on blue creature spells doesn't stop the colorless normal cast")
    void blueCreatureSpellBanAllowsNormalCast() {
        harness.addToBattlefield(player2, new LlawanCephalidEmpress());
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Arcane Proxy");
    }

    @Test
    @DisplayName("Effects stop the prototyped cast by its blue color even when it is cast for free")
    void blueCreatureSpellBanStopsFreePrototypedCast() {
        harness.addToBattlefield(player2, new LlawanCephalidEmpress());
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new ArcaneProxy()));

        assertThatThrownBy(() -> harness.castPrototyped(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Arcane Proxy");
    }

    @Test
    @DisplayName("A ban on blue creature spells stops the blue prototyped cast")
    void blueCreatureSpellBanStopsPrototypedCast() {
        harness.addToBattlefield(player2, new LlawanCephalidEmpress());
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castPrototyped(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Arcane Proxy");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can be cast prototyped without paying its mana cost")
    void canBeCastPrototypedForFree() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new ArcaneProxy()));

        harness.castPrototyped(player1, 0);
        harness.passBothPriorities();

        Permanent proxy = findPermanent(player1, "Arcane Proxy");
        assertThat(gqs.getEffectivePower(gd, proxy)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, proxy)).isEqualTo(1);
        assertThat(gqs.getEffectiveColors(gd, proxy)).containsExactly(CardColor.BLUE);
    }

    @Test
    @DisplayName("A cast that names no face asks whether it is prototyped")
    void asksWhetherTheCastIsPrototyped() {
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.BLUE, 7);
        harness.ensurePriority(player1);

        gs.playCard(gd, player1, CastRequest.forCard(0).openSteps(EnumSet.of(CastStep.FACE)).build());
        harness.handleListChoice(player1, "Cast Arcane Proxy prototyped");

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(4);
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(gd.manaValueOf(entry.getCard())).isEqualTo(3);
            assertThat(entry.getCard().getColors()).containsExactly(CardColor.BLUE);
        });
    }

    @Test
    @DisplayName("Casting it prototyped pays only its prototype mana cost and leaves it a colorless 4/3 elsewhere")
    void normalCharacteristicsAfterLeavingTheBattlefield() {
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castPrototyped(player1, 0);
        harness.passBothPriorities();

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, harness.getPermanentId(player1, "Arcane Proxy"));
        harness.passBothPriorities();

        Card proxy = gd.playerGraveyards.get(player1.getId()).getFirst();
        assertThat(gd.manaValueOf(proxy)).isEqualTo(7);
        assertThat(gd.colorsOf(proxy)).isEmpty();
        assertThat(proxy.getPower()).isEqualTo(4);
        assertThat(proxy.getToughness()).isEqualTo(3);
    }

    @Test
    @DisplayName("A copy of the prototyped permanent has its prototype characteristics")
    void copyKeepsPrototypeCharacteristics() {
        harness.setHand(player1, List.of(new ArcaneProxy()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castPrototyped(player1, 0);
        harness.passBothPriorities();
        UUID proxyId = harness.getPermanentId(player1, "Arcane Proxy");

        harness.setHand(player1, List.of(new Clone()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, proxyId);

        Permanent clone = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> !permanent.getId().equals(proxyId)).findFirst().orElseThrow();
        assertThat(gqs.getEffectivePower(gd, clone)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, clone)).isEqualTo(1);
        assertThat(gqs.getEffectiveColors(gd, clone)).containsExactly(CardColor.BLUE);
        assertThat(gqs.getPermanentManaValue(gd, clone)).isEqualTo(3);
    }

    @Test
    @DisplayName("A permission for spells with mana value 3 or less casts it from the graveyard prototyped only")
    void graveyardPermissionJudgesThePrototypedSpell() {
        harness.addToBattlefield(player1, new SerraParagon());
        harness.setGraveyard(player1, List.of(new ArcaneProxy()));
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLUE, 7);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0)).isInstanceOf(IllegalStateException.class);
        assertThat(castableFaces(Zone.GRAVEYARD)).containsExactly(CastOption.Face.PROTOTYPED);
        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).prototyped(true).build());
        harness.passBothPriorities();

        Permanent proxy = findPermanent(player1, "Arcane Proxy");
        assertThat(gqs.getEffectivePower(gd, proxy)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(4);
    }

    @Test
    @DisplayName("Can be cast prototyped from the top of the library")
    void castPrototypedFromLibraryTop() {
        harness.addToBattlefield(player1, new FutureSight());
        harness.setLibrary(player1, List.of(new ArcaneProxy()));
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThat(castableFaces(Zone.LIBRARY)).containsExactly(CastOption.Face.PROTOTYPED);
        assertThat(harness.publishedGameState(player1).playableLibraryTopCards()).singleElement()
                .satisfies(view -> assertThat(view.prototyped().manaCost()).isEqualTo("{1}{U}{U}"));
        gs.playCardFromLibraryTop(gd, player1, CastRequest.builder().prototyped(true).build());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, findPermanent(player1, "Arcane Proxy"))).isEqualTo(2);
    }

    @Test
    @DisplayName("Can be cast prototyped from exile")
    void castPrototypedFromExile() {
        ArcaneProxy card = new ArcaneProxy();
        harness.setHand(player1, List.of());
        gd.addToExile(player1.getId(), card);
        gd.grantExilePlayPermission(card.getId(), new ExilePlayPermissionEffect(player1.getId()), null,
                player1.getId(), Duration.PERMANENT);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThat(castableFaces(Zone.EXILE)).containsExactly(CastOption.Face.PROTOTYPED);
        assertThat(harness.publishedGameState(player1).playableExileCards()).singleElement()
                .satisfies(view -> assertThat(view.prototyped().power()).isEqualTo(2));
        gs.playCardFromExile(gd, player1, CastRequest.forCard(card.getId()).prototyped(true).build());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, findPermanent(player1, "Arcane Proxy"))).isEqualTo(2);
    }

    @Test
    @DisplayName("A card without prototype can't be cast prototyped")
    void cardWithoutPrototypeCannotBePrototyped() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castPrototyped(player1, 0)).isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Grizzly Bears");
    }

    private List<CastOption.Face> castableFaces(Zone zone) {
        return GameTestEngineContext.get().getBean(CastLegality.class).legalCasts(gd, player1.getId(),
                        gd.playerManaPools.get(player1.getId())).stream()
                .filter(option -> option.zone() == zone).map(CastOption::face).distinct().toList();
    }
}
