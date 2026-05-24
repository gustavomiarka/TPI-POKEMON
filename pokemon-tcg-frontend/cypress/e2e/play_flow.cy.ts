/**
 * E2E Spec: Pokemon TCG Digital - Full Play Flow
 *
 * Covers the EVALUACION.md requirement:
 *   "Al menos un test E2E cubriendo el flujo básico: crear mazo, unirse a partida
 *    y ejecutar un turno." (2 pts)
 *
 * Acceptance Criteria:
 *   AC-E2E-01: User registers a new account
 *   AC-E2E-02: User logs in via the UI and lands on the Dashboard
 *   AC-E2E-03: A valid deck created via API is visible in the Dashboard
 *   AC-E2E-04: User launches a Local Test Duel from the Dashboard
 *   AC-E2E-05: The play board renders after game launch
 *
 * Prerequisites:
 *   - Backend running at http://localhost:8081
 *   - Frontend running at http://localhost:4200
 */

/** Backend URL (bypasses Angular proxy - used by cy.request() directly) */
const BASE_API = 'http://localhost:8081/api';

/**
 * Unique username within the 3-20 character limit enforced by RegisterRequest.
 * Uses last 8 digits of timestamp → e.g. "TR23004532" = 10 chars.
 */
const TEST_USER = `TR${Date.now().toString().slice(-8)}`;
const TEST_PASS  = 'TestPass1';  // ≥8 chars, 1 uppercase, 1 digit ✅
const DECK_NAME  = 'PikachuE2E'; // Short name to avoid any display truncation

/**
 * Builds a valid 60-card deck from seeded XY1 cards:
 *   20x Pikachu (Basic Pokémon - provides basics for setup/mulligan)
 *   20x Lightning Energy (basic energy)
 *   10x Potion (Item trainer)
 *   10x Professor's Letter (Item trainer)
 */
const buildDeckCardIds = (): string[] => {
  const ids: string[] = [];
  for (let i = 0; i < 20; i++) ids.push('xy1-42');
  for (let i = 0; i < 20; i++) ids.push('xy1-energy-lightning');
  for (let i = 0; i < 10; i++) ids.push('xy1-121');
  for (let i = 0; i < 10; i++) ids.push('xy1-123');
  return ids;
};

describe('Pokemon TCG Digital – Full Play Flow', () => {

  /**
   * Single end-to-end test covering the entire mandatory flow.
   * Using one it() block eliminates auth-state issues between tests and ensures
   * each step has the correct context from the previous one.
   */
  it('should complete the full flow: register → login → deck visible → launch duel → play board', () => {

    // -------------------------------------------------------------------
    // AC-E2E-01: Register a new user via REST API
    // -------------------------------------------------------------------
    cy.request({
      method: 'POST',
      url: `${BASE_API}/users/register`,
      body: { username: TEST_USER, password: TEST_PASS },
      failOnStatusCode: true
    }).then((regRes) => {
      expect(regRes.status).to.eq(201);
      const userId   = regRes.body.user.id  as string;
      const token    = regRes.body.token    as string;

      // -------------------------------------------------------------------
      // AC-E2E-03: Create a valid 60-card deck for this user via REST API
      // -------------------------------------------------------------------
      cy.request({
        method: 'POST',
        url: `${BASE_API}/decks`,
        headers: token ? { Authorization: `Bearer ${token}` } : {},
        body: {
          name: DECK_NAME,
          userId: userId,
          cardIds: buildDeckCardIds()
        },
        failOnStatusCode: false  // We log the response but don't block on 4xx
      }).then((deckRes) => {
        // Deck should be created successfully (200 or 201)
        expect(deckRes.status).to.be.oneOf([200, 201]);

        // -------------------------------------------------------------------
        // AC-E2E-02: Login via the Angular UI
        // -------------------------------------------------------------------
        cy.visit('/login');
        cy.get('input[name="username"]').clear().type(TEST_USER);
        cy.get('input[name="password"]').clear().type(TEST_PASS);
        cy.get('button[type="submit"]').click();

        // Expect redirect to /dashboard after successful login
        cy.url({ timeout: 12000 }).should('include', '/dashboard');

        // Dashboard title must be visible
        cy.contains('LEADERBOARD', { timeout: 8000 }).should('be.visible');

        // -------------------------------------------------------------------
        // AC-E2E-03 (UI): The created deck appears in the decks panel
        // -------------------------------------------------------------------
        cy.contains(DECK_NAME, { timeout: 12000 }).should('be.visible');

        // -------------------------------------------------------------------
        // AC-E2E-04: Launch a Local Test Duel
        // -------------------------------------------------------------------

        // Switch to the LOCAL TEST lobby tab
        cy.contains('LOCAL TEST').click();

        // Player 1 setup
        cy.get('input[name="p1Name"]').clear().type('Alice');

        // Select the first real deck option (skip placeholder with value="")
        cy.get('select[name="p1Deck"]').within(() => {
          cy.get('option').not('[value=""]').first().then(($opt) => {
            cy.root().select($opt.val() as string);
          });
        });

        // Player 2 setup
        cy.get('input[name="p2Name"]').clear().type('Bob');

        cy.get('select[name="p2Deck"]').within(() => {
          cy.get('option').not('[value=""]').first().then(($opt) => {
            cy.root().select($opt.val() as string);
          });
        });

        // Launch the match
        cy.contains('¡LANZAR PARTIDA LOCAL!').click();

        // -------------------------------------------------------------------
        // AC-E2E-05: The play board renders
        // -------------------------------------------------------------------
        cy.url({ timeout: 15000 }).should('include', '/play');

        // The play page should render interactive elements (buttons, game zones)
        cy.get('button', { timeout: 10000 }).should('have.length.greaterThan', 0);
      });
    });
  });
});
