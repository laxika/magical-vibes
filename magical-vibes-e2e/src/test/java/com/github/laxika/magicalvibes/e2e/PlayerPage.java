package com.github.laxika.magicalvibes.e2e;

import com.github.laxika.magicalvibes.model.Player;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.Position;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * What one player does and sees in the browser. Every selector and all waiting is here: an action waits until the page
 * offers it, a check until the page shows it. Cards are named by zone and name, permanents also by who controls them.
 */
final class PlayerPage {

    /**
     * What tells that the server has answered an action: the step, the turn, the life totals, the log or its count of new
     * lines, the sizes of the stack and the graveyards, the prompts and what the big button does.
     */
    private static final String SHOWN_STATE = """
            [...document.querySelectorAll('[data-testid=step].active, [data-testid=turn], [data-testid=life], '
                    + '[data-testid=tabs], [data-testid=tab-content], [data-testid=prompts], [data-testid=actions]')]
                .map(element => (element.dataset.step ?? '') + element.textContent
                    + [...element.querySelectorAll('button')].map(button => button.disabled))
                .join('|')""";

    /** A spot on a land that stays free when other lands are stacked on it: each leaves a strip on the left. */
    private static final Position LEFT_EDGE = new Position(8, 40);

    private final Page page;
    private final String serverUrl;
    private final String username;

    PlayerPage(Page page, String serverUrl, String username) {
        this.page = page;
        this.serverUrl = serverUrl;
        this.username = username;
    }

    /** Logs in, which takes a player who is in a running game back to it. */
    void logInToGame() {
        logIn();
        page.waitForURL("**/game");
    }

    private void logIn() {
        page.navigate(serverUrl);
        page.getByLabel("Username").fill(username);
        page.getByLabel("Password").fill(E2eServer.PASSWORD);
        clickButton("Log in");
    }

    /** Registers the player with {@link E2eServer#PASSWORD}, which also logs them in, and waits for the lobby. */
    void register() {
        page.navigate(serverUrl + "/register");
        page.getByLabel("Username").fill(username);
        page.getByLabel("Password", exactly()).fill(E2eServer.PASSWORD);
        page.getByLabel("Confirm Password").fill(E2eServer.PASSWORD);
        clickButton("Create account");
        page.waitForURL("**/home");
    }

    void logOut() {
        clickButton("Log out");
        page.waitForURL(serverUrl + "/");
    }

    void logInToLobby() {
        logIn();
        page.waitForURL("**/home");
    }

    void createGame(String gameName, String deckName) {
        page.getByLabel("Game name").fill(gameName);
        page.getByLabel("Your deck").selectOption(deckName + " / CASUAL");
        clickButton("Create game");
        page.waitForURL("**/game");
    }

    void joinGame(String gameName, String deckName) {
        page.getByLabel("Join with").selectOption(deckName + " / CASUAL");
        page.locator(".game-row", new Page.LocatorOptions().setHasText(gameName))
                .getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Join")).click();
        page.waitForURL("**/game");
    }

    /** Checks the hand the player decides to keep or send back, in the order it is shown. */
    void expectOpeningHand(String... cardNames) {
        Locator cards = page.getByTestId("mulligan-hand").locator("[data-card-name]");
        assertThat(cards).hasCount(cardNames.length);
        for (int i = 0; i < cardNames.length; i++) {
            assertThat(cards.nth(i)).hasAttribute("data-card-name", cardNames[i]);
        }
    }

    void takeMulligan() {
        clickButton("Mulligan");
    }

    void keepHand() {
        clickButton("Keep Hand");
    }

    void putOnBottom(String cardName) {
        cardIn(page.getByTestId("mulligan-hand"), cardName).first().click();
        clickButton("Confirm Selection");
    }

    /** Plays a land from hand and waits until it is on the battlefield. */
    void playLand(String cardName) {
        Locator lands = permanents(cardName, "my", "");
        int before = lands.count();
        clickPlayable(cardName);
        assertThat(lands).hasCount(before + 1);
    }

    /** Begins to cast a spell from hand; what the cast asks for next is answered with the other methods. */
    void cast(String cardName) {
        clickPlayable(cardName);
    }

    private void clickPlayable(String cardName) {
        page.getByTestId("my-hand").locator(".playable" + named(cardName)).first().click();
    }

    /** Chooses a permanent the player is asked for, such as a target. */
    void choosePermanent(Player controller, String cardName) {
        clickOffered(controller, cardName, ".choosable-permanent");
    }

    /** Taps untapped permanents of the player's own for mana, each once it can be tapped. */
    void tapForMana(String cardName, int count) {
        Locator untapped = permanents(cardName, "my", ".tappable:not(.tapped)");
        for (int i = 0; i < count; i++) {
            Locator tapped = permanents(cardName, "my", ".tapped");
            int tappedBefore = tapped.count();
            untapped.last().click(new Locator.ClickOptions().setPosition(LEFT_EDGE));
            assertThat(tapped).hasCount(tappedBefore + 1);
        }
    }

    /** Pays for the spell being cast with the mana made, which finishes the cast. */
    void pay() {
        clickButton("Pay");
        assertThat(button("Pay")).hasCount(0);
    }

    void attackWith(String cardName) {
        clickOffered("my", cardName, ".can-attack");
    }

    /** Chooses the player's creature {@code blocker} to block the opponent's attacking {@code attacker}. */
    void block(String attacker, String blocker) {
        clickOffered("my", blocker, ".can-block");
        clickOffered("opponent", attacker, ".block-target");
    }

    /** Assigns {@code damage} more of an attacker's combat damage to the creature or player called {@code target}. */
    void assignDamage(String target, int damage) {
        Locator more = page.getByTestId("damage-assignment")
                .locator("[data-testid=damage-target][data-target-name=\"" + target + "\"]")
                .getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("+"));
        for (int i = 0; i < damage; i++) {
            more.click();
        }
    }

    void confirmDamage() {
        page.getByTestId("damage-assignment")
                .getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Confirm")).click();
    }

    /** Passes priority, and waits until the page shows what came of it. */
    void pass() {
        Locator pass = button("Pass Priority");
        assertThat(pass).isEnabled();
        Object before = page.evaluate(SHOWN_STATE);
        pass.click();
        page.waitForFunction("before => " + SHOWN_STATE + " !== before", before);
    }

    void confirmAttackers() {
        clickButton("Confirm Attackers");
    }

    void confirmBlockers() {
        clickButton("Confirm Blockers");
    }

    void expectNotInHand(String cardName) {
        assertThat(cardIn(page.getByTestId("my-hand"), cardName)).hasCount(0);
    }

    void expectOnBattlefield(Player controller, String cardName) {
        assertThat(permanents(controller, cardName).first()).isVisible();
    }

    void expectNotOnBattlefield(Player controller, String cardName) {
        assertThat(permanents(controller, cardName)).hasCount(0);
    }

    void expectInGraveyard(Player owner, String cardName) {
        page.getByTestId("graveyard-tab").click();
        assertThat(cardIn(page.getByTestId(whose(owner) + "-graveyard"), cardName).first()).isVisible();
    }

    void expectLife(Player player, int life) {
        assertThat(page.getByTestId(whose(player) + "-badge").getByTestId("life")).hasText(String.valueOf(life));
    }

    void expectTurn(int turn) {
        assertThat(page.getByTestId("turn")).hasText("Turn " + turn);
    }

    void expectWinner(Player winner) {
        assertThat(page.getByTestId("game-result")).hasText(winner.getUsername() + " wins!");
    }

    private void clickButton(String text) {
        button(text).click();
    }

    private Locator button(String text) {
        return page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(text).setExact(true));
    }

    private void clickOffered(Player controller, String cardName, String offer) {
        clickOffered(whose(controller), cardName, offer);
    }

    /** Clicks a permanent once the page marks it with {@code offer}, the class of what a click on it would do. */
    private void clickOffered(String whose, String cardName, String offer) {
        permanents(cardName, whose, offer).first().click();
    }

    private Locator permanents(Player controller, String cardName) {
        return permanents(cardName, whose(controller), "");
    }

    /** The permanents called {@code cardName} on one side of the battlefield that match the CSS {@code state}. */
    private Locator permanents(String cardName, String whose, String state) {
        return page.getByTestId(whose + "-battlefield").locator("[data-testid=permanent]" + state + named(cardName));
    }

    private static Page.GetByLabelOptions exactly() {
        return new Page.GetByLabelOptions().setExact(true);
    }

    private static Locator cardIn(Locator zone, String cardName) {
        return zone.locator(named(cardName));
    }

    private static String named(String cardName) {
        return "[data-card-name=\"" + cardName + "\"]";
    }

    /** How the page's test ids name {@code player}: as the one looking or as the opponent. */
    private String whose(Player player) {
        return player.getUsername().equals(username) ? "my" : "opponent";
    }
}
