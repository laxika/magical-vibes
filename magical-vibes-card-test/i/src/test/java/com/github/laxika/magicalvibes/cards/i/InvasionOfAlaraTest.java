package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.a.AwakenTheMaelstrom;
import com.github.laxika.magicalvibes.cards.b.BloodPet;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.d.DrownInTheLoch;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.m.MaelstromNexus;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.cards.u.UpTheBeanstalk;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.service.battle.BattleDefeatSupport;
import java.util.List;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({InvasionOfAlara.class, AwakenTheMaelstrom.class, CounselOfTheSoratami.class,
        GrizzlyBears.class, HillGiant.class, Plains.class, ThaliaGuardianOfThraben.class})
class InvasionOfAlaraTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles until it finds two qualifying cards, casts the chosen one free and puts the other into hand")
    void findsTwoQualifyingCardsAndCastsOne() {
        CounselOfTheSoratami castCard = new CounselOfTheSoratami();
        GrizzlyBears untouched = new GrizzlyBears();
        HillGiant handCard = new HillGiant();
        Plains land = new Plains();
        harness.setLibrary(player1, List.of(land, handCard, castCard, untouched));
        castInvasion();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouched);
        assertCastOffer("Hill Giant");
        harness.handleMayAbilityChosen(player1, false);
        assertCastOffer("Counsel of the Soratami");
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(handCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouched, land);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == castCard
                && entry.getEntryType() == StackEntryType.SORCERY_SPELL);
    }

    @Test
    @DisplayName("Offers the only qualifying card when the library has fewer than two")
    void offersOnlyOneQualifyingCard() {
        CounselOfTheSoratami onlyQualifyingCard = new CounselOfTheSoratami();
        Plains land = new Plains();
        harness.setLibrary(player1, List.of(land, onlyQualifyingCard));
        castInvasion();

        assertCastOffer("Counsel of the Soratami");
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == onlyQualifyingCard
                && entry.getEntryType() == StackEntryType.SORCERY_SPELL);
    }

    @Test
    @DisplayName("When neither card is cast, one chosen qualifying card goes to hand and the other stays exiled")
    void declineFreeCastPutsOneQualifyingCardIntoHand() {
        CounselOfTheSoratami first = new CounselOfTheSoratami();
        GrizzlyBears second = new GrizzlyBears();
        harness.setLibrary(player1, List.of(first, second));
        castInvasion();

        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleMultipleCardsChosen(player1, List.of(second.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(second);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards).extracting(entry -> entry.card()).containsExactly(first);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Declining to pay the chosen card's cost increase lets the caster choose the hand card; the other stays exiled")
    void unpaidCostIncreaseLeavesTheHandChoice() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(counsel, bears));
        castInvasion();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Plains());

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(bears);
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);
        declineRemainingCastOffers();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
        assertThat(gd.exiledCards).extracting(entry -> entry.card()).contains(counsel);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(counsel);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == counsel);
    }

    @Test
    @CardUsed({Shock.class, BloodPet.class})
    @DisplayName("A targeted chosen card chooses its target before its cost increase is asked, and the other card goes to hand only once it is cast")
    void targetIsChosenBeforeTheCostIncrease() {
        Shock shock = new Shock();
        GrizzlyBears bears = new GrizzlyBears();
        Plains land = new Plains();
        harness.setLibrary(player1, List.of(land, shock, bears));
        castInvasion();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent bloodPet = harness.addToBattlefieldAndReturn(player1, new BloodPet());
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());

        assertCastOffer("Shock");
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, bloodPet.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(bears);
        gs.activateAbility(gd, player1, gd.playerBattlefields.get(player1.getId()).indexOf(bloodPet), null, 0, null, null, null, null, null, null);
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack.getLast().getCard()).isSameAs(shock);
        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(bloodPet.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(plains.isTapped()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @CardUsed({Shock.class})
    @DisplayName("Declining the cost increase after the target is chosen lets the caster choose the hand card; the other stays exiled")
    void decliningAfterTheTargetLeavesTheHandChoice() {
        Shock shock = new Shock();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(shock, bears));
        castInvasion();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Plains());

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);
        declineRemainingCastOffers();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
        assertThat(gd.exiledCards).extracting(entry -> entry.card()).contains(shock);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == shock);
        harness.assertLife(player2, 20);
    }

    private void assertCastOffer(String cardName) {
        PendingInteraction.MayAbilityChoice offer =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(offer).isNotNull();
        assertThat(offer.description().renderPublic()).contains("Cast " + cardName);
    }

    private void declineRemainingCastOffers() {
        while (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice offer
                && offer.description().renderPublic().contains("Cast ")) {
            harness.handleMayAbilityChosen(player1, false);
        }
    }

    private void castInvasion() {
        harness.setHand(player1, List.of(new InvasionOfAlara()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).targetId(player2.getId()).build());
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Returns all exiled cards to the library when none qualify")
    void noQualifyingCardsReturnToLibrary() {
        Plains first = new Plains();
        InvasionOfAlara second = new InvasionOfAlara();
        harness.setLibrary(player1, List.of(first, second));

        castInvasion();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(first, second);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Skips nonland cards with mana value greater than four")
    void skipsExpensiveNonlandCards() {
        InvasionOfAlara expensive = new InvasionOfAlara();
        GrizzlyBears first = new GrizzlyBears();
        HillGiant second = new HillGiant();
        Plains untouched = new Plains();
        harness.setLibrary(player1, List.of(expensive, first, second, untouched));
        castInvasion();

        assertCastOffer("Grizzly Bears");
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(second);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouched, expensive);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == first
                && entry.getEntryType() == StackEntryType.CREATURE_SPELL);
    }

    @Test
    @DisplayName("Declining to cast the only qualifying card puts it in hand")
    void declineOnlyQualifyingCardPutsItIntoHand() {
        CounselOfTheSoratami card = new CounselOfTheSoratami();
        Plains land = new Plains();
        harness.setLibrary(player1, List.of(land, card));
        castInvasion();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(card);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Awaken the Maelstrom cannot be cast without an opponent's permanent to target")
    void defeatWithoutLegalTargetsLeavesBattleExiled() {
        harness.setLibrary(player1, List.of());
        castInvasion();
        gd.playerBattlefields.get(player2.getId()).clear();
        var battle = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof InvasionOfAlara)
                .findFirst().orElseThrow();
        battle.setCounterCount(CounterType.DEFENSE, 0);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(BattleDefeatSupport.class)
                .checkAfterDefenseRemoved(gd, battle));

        harness.passBothPriorities();

        assertThat(gd.exiledCards).extracting(entry -> entry.card()).contains(battle.getCard());
        assertThat(gd.stack).noneMatch(entry -> entry.getEntryType() == StackEntryType.SORCERY_SPELL);
    }

    @Test
    @DisplayName("Defeating the Siege offers a choice before casting its targeted back face")
    void defeatOffersCastChoice() {
        harness.setLibrary(player1, List.of());
        castInvasion();
        harness.addToBattlefield(player2, new Plains());
        var battle = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof InvasionOfAlara)
                .findFirst().orElseThrow();
        battle.setCounterCount(CounterType.DEFENSE, 0);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(BattleDefeatSupport.class)
                .checkAfterDefenseRemoved(gd, battle));

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNotNull();
    }

    @Test
    @DisplayName("The targeted back face is cast transformed from exile with the front face's mana value")
    void defeatCastsTargetedBackFaceTransformed() {
        harness.setLibrary(player1, List.of());
        castInvasion();
        Permanent plains = harness.addToBattlefieldAndReturn(player2, new Plains());
        var battle = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof InvasionOfAlara)
                .findFirst().orElseThrow();
        battle.setCounterCount(CounterType.DEFENSE, 0);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(BattleDefeatSupport.class)
                .checkAfterDefenseRemoved(gd, battle));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.handlePermanentChosen(player1, player1.getId());
        harness.handlePermanentChosen(player1, plains.getId());

        var spell = gd.stack.getLast();
        assertThat(spell.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(spell.isCastTransformed()).isTrue();
        assertThat(spell.getSourceZone()).isEqualTo(Zone.EXILE);
        assertThat(gd.spellManaValueOf(spell)).isEqualTo(5);
    }

    @Test
    @CardUsed({UpTheBeanstalk.class})
    @DisplayName("The back face cast transformed triggers \"whenever you cast a spell with mana value 5 or greater\"")
    void transformedCastTriggersOnTheFrontFacesManaValue() {
        harness.addToBattlefield(player1, new UpTheBeanstalk());
        GrizzlyBears drawn = new GrizzlyBears();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(drawn));

        defeatAndCastAwakenTheMaelstrom();

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Up the Beanstalk");
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
    }

    @Test
    @CardUsed({MaelstromNexus.class})
    @DisplayName("A cascade given to the back face cast transformed digs below the front face's mana value of 5")
    void transformedCastCascadesOffTheFrontFacesManaValue() {
        harness.addToBattlefield(player1, new MaelstromNexus());
        harness.setLibrary(player1, List.of(new HillGiant(), new Plains()));

        defeatAndCastAwakenTheMaelstrom();
        harness.passBothPriorities();

        List<String> castable = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards().stream().map(Card::getName).toList();
        assertThat(castable).containsExactly("Hill Giant");
    }

    @Test
    @CardUsed({DrownInTheLoch.class})
    @DisplayName("Drown in the Loch can't target the back face cast transformed above its controller's graveyard count")
    void manaValueCounterspellReadsTheFrontFacesManaValue() {
        defeatAndCastAwakenTheMaelstrom();
        harness.setGraveyard(player1, List.of(new Plains(), new Plains()));
        harness.setHand(player2, List.of(new DrownInTheLoch()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.passPriority(player1);
        UUID spellId = gd.stack.getLast().getCard().getId();

        assertThatThrownBy(() -> harness.castInstant(player2, 0, 0, spellId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({DrownInTheLoch.class})
    @DisplayName("Drown in the Loch counters the back face cast transformed when its controller has five graveyard cards")
    void manaValueCounterspellCountersAtTheFrontFacesManaValue() {
        defeatAndCastAwakenTheMaelstrom();
        harness.setGraveyard(player1, List.of(new Plains(), new Plains(), new Plains(), new Plains(), new Plains()));
        harness.setHand(player2, List.of(new DrownInTheLoch()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.passPriority(player1);
        UUID spellId = gd.stack.getLast().getCard().getId();

        harness.castInstant(player2, 0, 0, spellId);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Plains");
    }

    @Test
    @CardUsed({Twincast.class})
    @DisplayName("A copy of the back face cast transformed has mana value 0")
    void copyOfTransformedCastHasManaValueZero() {
        defeatAndCastAwakenTheMaelstrom();
        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.passPriority(player1);
        UUID spellId = gd.stack.getLast().getCard().getId();

        harness.castInstant(player2, 0, spellId);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        StackEntry copy = gd.stack.stream().filter(StackEntry::isCopy).findFirst().orElseThrow();
        assertThat(copy.getCard().getName()).isEqualTo("Awaken the Maelstrom");
        assertThat(gd.spellManaValueOf(copy)).isZero();
    }

    @Test
    @CardUsed({MaelstromNexus.class})
    @DisplayName("Awaken the Maelstrom copies the one of its controller's permanents they choose")
    void awakenTheMaelstromCopiesTheChosenPermanent() {
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
        Permanent nexus = harness.addToBattlefieldAndReturn(player1, new MaelstromNexus());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Plains(), new Plains(), new Plains(), new Plains()));
        defeatAndCastAwakenTheMaelstrom();
        // Maelstrom Nexus gives the spell cascade, whose trigger resolves first and finds only lands.
        for (int i = 0; i < 10 && !(gd.interaction.activeInteraction() instanceof PendingInteraction.PermanentChoice); i++) {
            if (gd.interaction.activeInteraction() == null) {
                harness.passBothPriorities();
            } else {
                harness.handleMayAbilityChosen(player1, false);
            }
        }

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .containsExactlyInAnyOrder(plains.getId(), nexus.getId());
        harness.handlePermanentChosen(player1, nexus.getId());

        assertThat(findPermanents(player1, "Maelstrom Nexus")).hasSize(2)
                .anyMatch(permanent -> permanent.getCard().isToken());
        assertThat(findPermanents(player1, "Plains")).containsExactly(plains);
    }

    /** Defeats an Invasion of Alara put onto the battlefield and casts Awaken the Maelstrom, the first spell this turn. */
    private void defeatAndCastAwakenTheMaelstrom() {
        Permanent plains = harness.addToBattlefieldAndReturn(player2, new Plains());
        Permanent battle = harness.addToBattlefieldAndReturn(player1, new InvasionOfAlara());
        battle.setCounterCount(CounterType.DEFENSE, 0);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(BattleDefeatSupport.class)
                .checkAfterDefenseRemoved(gd, battle));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handlePermanentChosen(player1, plains.getId());
        assertThat(gd.stack).anyMatch(StackEntry::isCastTransformed);
    }

    @Test
    @DisplayName("Cards are exiled and named also when none qualifies")
    void exilesAndNamesCardsWhenNoneQualifies() {
        harness.setLibrary(player1, List.of(new Plains()));

        castInvasion();

        assertThat(gd.gameLog).anyMatch(line -> line.plainText().contains("exiles")
                && line.plainText().contains("Plains"));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().contains("bottom"));
    }

    @Test
    @DisplayName("Every card exiled before the free-cast choice is named")
    void namesTheExiledCards() {
        harness.setLibrary(player1, List.of(new Plains(), new GrizzlyBears()));

        castInvasion();

        assertThat(gd.gameLog).anyMatch(line -> line.plainText().contains("exiles")
                && line.plainText().contains("Plains") && line.plainText().contains("Grizzly Bears"));
    }
}
