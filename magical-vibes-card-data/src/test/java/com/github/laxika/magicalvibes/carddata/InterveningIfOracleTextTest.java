package com.github.laxika.magicalvibes.carddata;

import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.CardSet;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.Condition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Compares the conditions of every card's triggered abilities with its Oracle text. Only an "if" printed right after the
 * trigger condition is an intervening "if", checked again as the ability resolves (CR 603.4); a condition that is part
 * of the trigger event ("during your turn", "while it has a counter on it", "deals 4 or more damage") is checked only as
 * the event occurs (CR 603.2). Written the wrong way, an opponent's copy of a "during your turn" ability did nothing,
 * since it wasn't the turn of the copy's controller.
 *
 * <p>It reads the abilities a card has itself, not those it gives to other objects, whose text it doesn't print in full.
 */
@Tag("scryfall")
class InterveningIfOracleTextTest {

    /** "When/Whenever/At [trigger event], if [condition]", up to the end of the condition. */
    private static final Pattern PRINTED_IF =
            Pattern.compile("\\b(?:When|Whenever|At)\\b[^.\\n]*?, (if\\b[^.,\\n]*)");

    /** The keywords whose rules, not the card's text, have the "if", with what the condition of their ability reads. */
    private static final Map<String, Pattern> KEYWORD_IFS = Map.ofEntries(
            Map.entry("Casualty", Pattern.compile("CasualtyCostPaid")),
            Map.entry("Daybound", Pattern.compile("NoSpellsCastLastTurn")),
            Map.entry("Gift", Pattern.compile("GiftPromised")),
            Map.entry("Graft", Pattern.compile("PLUS_ONE_PLUS_ONE")),
            Map.entry("Impending", Pattern.compile("CastForAlternateCost")),
            Map.entry("Nightbound", Pattern.compile("PreviousActivePlayerCastTwoOrMoreSpellsLastTurn")),
            Map.entry("Offspring", Pattern.compile("Kicked")),
            Map.entry("Ravenous", Pattern.compile("XValue")),
            Map.entry("Renown", Pattern.compile("NotCondition\\[inner=SourceIsRenowned")),
            Map.entry("Replicate", Pattern.compile("RepeatedAdditionalCostCount|XValue")),
            Map.entry("Soulbond", Pattern.compile("SourceCanSoulbond|SourceIsPaired")),
            Map.entry("Squad", Pattern.compile("RepeatedAdditionalCostCount")),
            Map.entry("To solve", Pattern.compile("NotCondition\\[inner=SourceIsSolved")),
            Map.entry("Vanishing", Pattern.compile("counterType=TIME")));

    /** Conditions that are usually part of the trigger event, with what a printed "if" about them says. */
    private static final Map<String, Pattern> PRINTED_AS = Map.of(
            "ControllerTurn[", Pattern.compile("your turn"),
            "NotControllerTurn[", Pattern.compile("not your turn|opponent's turn"),
            "ControllerMainPhase[", Pattern.compile("main phase"),
            "DuringCombat[", Pattern.compile("combat"),
            "DuringDeclareAttackers[", Pattern.compile("declare attackers"),
            "EnteredFromZone[", Pattern.compile("entered from"),
            "AttacksAlone[", Pattern.compile("alone"),
            "SourceIsSolved[", Pattern.compile("solved"),
            "SourceClassLevelAtLeast[", Pattern.compile("level"),
            "MaxSpeed[", Pattern.compile("max speed"));

    private static final List<Card> CARDS = new ArrayList<>();

    @BeforeAll
    static void constructEveryCard() {
        Card.clearOracleRegistry();
        CardRegistry registry = new CardRegistry(SharedCacheLoaders.storedSets());
        registry.load();
        Set<Class<?>> seen = new HashSet<>();
        for (CardSet set : CardSet.values()) {
            for (CardPrinting printing : registry.getPrintings(set)) {
                for (Card card = printing.factory().get(); card != null; card = card.getBackFaceCard()) {
                    if (card.getCardText() != null && seen.add(card.getClass())) {
                        CARDS.add(card);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("A triggered ability has an intervening \"if\" only where its card prints one or a keyword has one")
    void everyInterveningIfIsPrinted() {
        List<String> violations = new ArrayList<>();
        int[] checked = new int[1];
        eachInterveningIf((card, condition) -> {
            checked[0]++;
            if (!isKeywordIf(card, condition) && printedIfs(card).isEmpty()) {
                violations.add(describe(card, condition));
            }
        });

        assertThat(checked[0]).as("sanity: intervening ifs found").isGreaterThan(1000);
        assertThat(violations).as("a condition of the trigger event is withEventCondition, not withInterveningIf").isEmpty();
    }

    @Test
    @DisplayName("A condition on when or how the event occurs is an intervening \"if\" only where the \"if\" says so")
    void eventConditionsAreNotPartOfAnIf() {
        List<String> violations = new ArrayList<>();
        eachInterveningIf((card, condition) -> {
            if (!isKeywordIf(card, condition) && !conditionsPrintedInAnIf(card, condition, false)) {
                violations.add(describe(card, condition));
            }
        });

        assertThat(violations).as("move the part that isn't in the printed \"if\" to withEventCondition").isEmpty();
    }

    @Test
    @DisplayName("An \"if\" about whose turn it is, printed after the trigger condition, is checked again on resolution")
    void printedTurnIfsAreInterveningIfs() {
        List<String> violations = new ArrayList<>();
        for (Card card : CARDS) {
            for (TriggeredAbility ability : card.getTriggeredAbilities()) {
                Condition condition = ability.options().eventCondition();
                if (condition != null && reads(condition, "ControllerTurn[", "NotControllerTurn[")
                        && conditionsPrintedInAnIf(card, condition, true)) {
                    violations.add(describe(card, condition));
                }
            }
        }

        assertThat(violations).as("a printed \"if\" is withInterveningIf, not withEventCondition").isEmpty();
    }

    private static void eachInterveningIf(BiConsumer<Card, Condition> visitor) {
        for (Card card : CARDS) {
            for (TriggeredAbility ability : card.getTriggeredAbilities()) {
                if (ability.options().interveningIf() != null) {
                    visitor.accept(card, ability.options().interveningIf());
                }
            }
        }
    }

    /**
     * Whether the printed "if"s of {@code card} say each of the {@link #PRINTED_AS} conditions {@code condition} reads.
     */
    private static boolean conditionsPrintedInAnIf(Card card, Condition condition, boolean turnOnly) {
        List<String> ifs = printedIfs(card);
        return PRINTED_AS.entrySet().stream()
                .filter(entry -> !turnOnly || entry.getKey().endsWith("ControllerTurn["))
                .filter(entry -> reads(condition, entry.getKey()))
                .allMatch(entry -> ifs.stream().anyMatch(text -> entry.getValue().matcher(text).find()));
    }

    private static boolean isKeywordIf(Card card, Condition condition) {
        return KEYWORD_IFS.entrySet().stream().anyMatch(entry -> card.getCardText().contains(entry.getKey())
                && entry.getValue().matcher(condition.toString()).find());
    }

    /** Whether {@code condition}, or a part of it, is one of {@code conditions}, each a record's name and its bracket. */
    private static boolean reads(Condition condition, String... conditions) {
        String text = condition.toString();
        for (String name : conditions) {
            if (Pattern.compile("(?<![A-Za-z])" + Pattern.quote(name)).matcher(text).find()) {
                return true;
            }
        }
        return false;
    }

    private static List<String> printedIfs(Card card) {
        return PRINTED_IF.matcher(card.getCardText()).results().map(match -> match.group(1)).toList();
    }

    private static String describe(Card card, Condition condition) {
        return card.getClass().getSimpleName() + ": " + condition + " in \"" + card.getCardText() + "\"";
    }
}
