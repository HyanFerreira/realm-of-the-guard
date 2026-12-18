# Realm of the Guard Roadmap

This roadmap captures the intended player fantasy, scope and implementation order. It is deliberately incremental: every milestone should produce a playable loop without requiring MineColonies-scale simulation.

## Vision

Realm of the Guard transforms vanilla villages into player-governed medieval realms.

The player begins as an outsider, earns trust through trade and protection, registers a settlement, develops freely built structures, organizes a professional guard, governs through a council, unites villages and completes a public coronation to become king.

The mod does not automatically construct a city for the player. It recognizes and gives purpose to what the player builds.

## Product boundaries

### Core promises

- Vanilla villagers become residents and political subjects without being replaced.
- Player-built structures are recognized through a Domain Ledger.
- Authority is earned through legitimacy, population, buildings and service.
- Military power depends on settlement infrastructure and resources.
- Rally of the Guard remains the tactical foundation.
- Progression culminates in a kingdom with a capital, vassal settlements and royal guard.

### Non-goals for the first public release

- Automatic block-by-block construction by NPCs.
- Full production-chain simulation.
- Hundreds of custom human NPC models.
- Procedurally generated rival kingdoms.
- Siege engines and large-scale destruction.
- PvP conquest and grief-protection framework.
- Dynastic marriage, children and hereditary succession.

These may become later expansions, but they must not block the first complete kingdom loop.

## Player progression

```text
Outsider
   ↓
Ally
   ↓
Protector
   ↓
Steward
   ↓
Lord
   ↓
High Lord
   ↓
King
```

Suggested meaning:

- **Outsider:** no authority; normal vanilla interaction.
- **Ally:** recognized positive relationship and access to local requests.
- **Protector:** may register the settlement after proving military service.
- **Steward:** manages storage, projects and limited decrees.
- **Lord:** appoints councilors, recruits through settlement resources and commands the local military.
- **High Lord:** controls multiple settlements and appoints local administrators.
- **King:** owns a capital, issues realm-wide decrees and commands the royal hierarchy.

A crown represents completed legitimacy. Crafting or finding one never grants authority by itself.

## Phase 0 — Foundation and integration contract

Goal: establish a clean technical base before gameplay data becomes expensive to migrate.

### Realm work

- Keep common and client source sets separated.
- Establish registries, networking bootstrap and configuration conventions.
- Select the persistence mechanism after a small Data Attachment prototype.
- Define codecs with explicit schema versions.
- Establish unit-test and GameTest source sets.
- Add development dependencies for Guard Villagers and Rally through reproducible repositories or published artifacts.
- Change both integrations from `suggests` to versioned `depends` once used.

### Rally work

- Fix reproducible build and publish a consumable development artifact.
- Extract tactical operations from networking handlers into `GuardCommandService`.
- Add recruitment `BEFORE` and `AFTER` events.
- Add tactical-order events.
- Add structured eligibility callbacks.
- Add a read-only presentation provider for rank and settlement labels.
- Publish API version documentation.

### Acceptance criteria

- Both projects build from clean clones on Java 21.
- Realm can run a dedicated development server with required dependencies.
- Realm calls one Rally command service in a proof-of-concept integration test.
- Rally works unchanged when Realm is absent.
- No Realm class is referenced from Rally.

### Implementation status

- [x] Common/client source sets, versioned required dependencies and reproducible sibling Rally resolution.
- [x] Persistent Fabric Data Attachment prototype with explicit schema versions and migration defaults.
- [x] Rally command service plus recruitment `BEFORE` and `AFTER` events.
- [x] Public Rally API documentation and unit/contract tests.
- [x] Dedicated development server boot with Realm, Rally and Guard Villagers loaded together.
- [x] One-way dependency boundary: Realm imports Rally's public API and Rally has no Realm references.
- [x] Rally tactical-order `BEFORE` and `AFTER` events for the public command-service surface.
- [x] Structured eligibility callbacks and read-only rank/settlement presentation provider.
- [x] Realm networking conventions plus server GameTest coverage for registration, authorization and anchor recovery.

## Phase 1 — Settlement charter and Protector loop

Goal: let the player turn a vanilla village into a named, persistent settlement.

### Gameplay

- Add the Domain Ledger.
- Use a village bell as the initial settlement anchor.
- Detect nearby beds, workstations and villagers for a registration preview.
- Require positive standing and a protection achievement.
- Allow the player to name the settlement.
- Grant the Protector title.
- Display population, guards, center, current title and basic legitimacy.

### Legitimacy sources

- Trading with residents.
- Defeating a raid affecting the settlement.
- Curing a resident zombie villager.
- Completing settlement requests.
- Donating food or essential resources.
- Maintaining hired guards assigned to the settlement.

### Legitimacy losses

- Damaging or killing residents.
- Stealing protected treasury resources.
- Excessive taxation in later phases.
- Failing major requests or abandoning an active crisis.

### Acceptance criteria

- Settlement survives save/reload and server restart.
- Two settlements can exist in one dimension without sharing data.
- Membership and management are validated on the server.
- Destroyed or moved anchors produce a recoverable state instead of data loss.

### Implementation status

#### Complete in the current developer build

- [x] Domain Ledger item, recipe, model, translations and creative inventory entry.
- [x] Bell-anchored, two-step registration with a live preview and 30-second confirmation window.
- [x] Live counts for villagers, beds, workstations and Guard Villagers guards within 32 blocks.
- [x] Versioned per-dimension persistence with migration from the initial settlement schema.
- [x] Multiple settlements with unique anchors and a minimum 64-block separation.
- [x] Ruler-authorized renaming, legitimacy changes and administrative ownership recovery.
- [x] Protector title, center, population, guards, ruler and legitimacy displayed in the settlement summary.
- [x] Legitimacy changes for local raider kills, Rally guard recruitment and harming or killing residents.
- [x] Missing bell state is recoverable without deleting settlement data; replacing it at the same position restores the anchor.
- [x] Stable `RealmTester` development identity prevents ownership changes between `runClient` sessions.
- [x] Dedicated, server-authorized settlement naming screen with bounded payload codecs and distance/item revalidation.

#### Partial or pending

- [x] Server-side ruler authorization plus persistent resident and guard membership by entity UUID.
- [x] Missing anchors can be reassigned safely to a nearby replacement bell without losing settlement identity or progress.
- [x] Bounded persistent legitimacy history with per-source cooldowns for repeatable rewards.
- [x] Positive local villager standing and at least one persistent raid victory before registration.
- [ ] **Partial:** trading, raid-victory and zombie-villager curing rewards are active; requests, donations and guard-maintenance rewards depend on later systems.
- [ ] Treasury theft, taxation and failed-crisis legitimacy losses from later systems.
- [x] Automatic bounded assignment and persistence of loaded residents and recruited/loaded guards to their nearest settlement.

## Phase 2 — Domain Ledger and recognized buildings

Goal: allow freeform construction to drive settlement progression.

### Scanner MVP

- Add automatic enclosed-space flood fill.
- Enforce scan radius, volume, height, block-budget and timeout limits.
- Produce a server result with client-side outline preview.
- Add confirm and cancel flows.
- Reject overlap with registered buildings.
- Add manual two-corner selection fallback.
- Persist and display registered bounds on the settlement map.

### Data-driven catalog

- Load building definitions from JSON.
- Support exact blocks and block tags.
- Report fulfilled and missing requirements.
- Add schema validation and useful data-pack error logging.
- Generate built-in definitions and tags through datagen.

### First buildings

1. **Town center:** bell and administrative anchor.
2. **Warehouse:** four storage chests and one lectern.
3. **Barracks:** beds, armor stands, storage and grindstone.

### Validation

- Track buildings by chunk.
- Mark affected buildings dirty on relevant block changes.
- Revalidate through a bounded queue.
- Change broken buildings to inoperable instead of deleting them.
- Reactivate repaired buildings automatically.

### Acceptance criteria

- A normal closed house can be discovered automatically.
- An open structure can be registered manually.
- An oversized or leaking scan cannot stall the server.
- Removing a required block suspends the building effect.
- Repair restores the effect without re-registering.

### Implementation status

- [x] Automatic enclosed-space flood fill with radius, height, interior-cell, block-budget, volume and wall-clock limits.
- [x] Server-authored 30-second preview with client-side bounds outline plus confirm and cancel flows.
- [x] Overlap and settlement-territory rejection with persistent, schema-versioned building bounds.
- [x] Deterministic manual two-corner selection using the same limits and validation path.
- [x] Data-pack building catalog with schema checks, exact-block and block-tag requirements, and useful load errors.
- [x] Built-in town center, warehouse and barracks definitions.
- [x] Requirement snapshots and a bounded periodic audit that suspends broken buildings and reactivates repaired ones.
- [ ] **Partial:** periodic validation is bounded to four buildings per audit; chunk indexing and immediate dirty marking on block changes are pending.

## Phase 3 — Treasury, projects and institutional recruitment

Goal: make buildings affect gameplay and make royal recruitment feel powerful without becoming free power.

### Warehouse and treasury

- Designate protected inventories within the warehouse.
- Define deposit and withdrawal permissions.
- Record transactions for administrative feedback.
- Add settlement projects that reserve real items.
- Prevent duplication through atomic server transactions.

### Military capacity

- Barracks provide a configurable number of military slots.
- Population limits maximum sustainable military size.
- Armory supplies define available equipment tiers.
- Food and treasury resources contribute to recruitment and upkeep.

### Rally integration

- Intercept Rally recruitment through its public policy event.
- Let authorized rulers pay from settlement resources.
- Keep ordinary personal recruitment available according to Rally configuration.
- Record settlement and starting rank after successful recruitment.
- Roll back the full transaction if any step fails.

### Acceptance criteria

- A ruler with valid infrastructure recruits without personal emerald payment.
- The settlement still pays configured resources.
- Missing capacity, equipment or funds produces a clear denial.
- A non-ruler follows normal Rally recruitment rules.
- Disconnects or duplicate clicks cannot charge twice or create partial state.

### Implementation status

- [x] Inventories inside active warehouse bounds form the settlement treasury and reject use/break attempts by non-rulers.
- [x] Atomic multi-inventory item reservation with exact-slot rollback and commit semantics.
- [x] Active barracks provide four military slots, capped further to one guard per two persistent residents.
- [x] Rally API version 2 transactional recruitment policy: governed recruitment uses treasury funds and zero personal cost.
- [x] Non-rulers and recruitment outside a governed settlement retain Rally's configured personal payment path.
- [x] Successful recruitment persists guard membership and legitimacy; capacity, infrastructure and funds produce server denials.
- [x] Bounded persistent treasury audit with item, amount, actor, reason and game time plus an administrative history command.
- [x] Persistent settlement projects with partial funding, real-item reservation, explicit completion and atomic cancellation refunds.
- [x] Active armories reserve and equip the best complete leather, iron or diamond kit; recruitment and daily upkeep consume warehouse provisions.
- [x] Successful institutional recruitment creates a persistent Recruit record consumed by the Phase 5 presentation model.

## Phase 4 — Government, council and meaningful decrees

Goal: transform settlement management from a status screen into decision-making.

### Profession-based council

- Farmer or butcher: provisions.
- Armorer or weaponsmith: military equipment.
- Librarian: records, research and reports.
- Cleric: legitimacy and ceremony.
- Cartographer: expansion and regional information.
- Mason: public projects and fortification requirements.

Council appointments require resident profession, loyalty and an available office in the council hall.

### Initial decrees

- Reduced taxes: loyalty benefit, lower income.
- War tribute: temporary income, loyalty cost.
- Military service: more capacity, prosperity or loyalty cost.
- Reinforced rations: faster military recovery, higher food consumption.
- Curfew: greater safety during threats, reduced productivity.
- Festival: treasury and food cost, legitimacy and loyalty gain.

### Resident interaction

- Ask about settlement condition.
- View a profession-specific need.
- Ask opinion of the ruler.
- Invite eligible resident to council.
- Receive rumors or warnings from unemployed villagers and nitwits.

### Acceptance criteria

- Council roles unlock specific information or actions.
- Decrees have visible benefits and costs.
- Opinion is based on Realm loyalty plus selected vanilla reputation signals.
- No decree generates resources without an explainable source.

### Implementation status

- [x] Persistent council seats for provisions, armaments, records, ceremonies, expansion and public works.
- [x] Council hall infrastructure, resident-membership checks, profession eligibility, loaded-entity validation and a minimum loyalty gate.
- [x] Persistent resident loyalty seeded from vanilla reputation and exposed through a ruler-only opinion command.
- [x] Server-authored `military_service` decree with loyalty cost, three-day duration and a two-slot infrastructure bonus.
- [x] Atomic `festival` decree with emerald and bread costs, loyalty gain and legitimacy gain.
- [ ] Remaining reduced-tax, war-tribute, reinforced-rations and curfew effects, plus richer resident dialogue and rumors.

## Phase 5 — Military hierarchy and squads

Goal: evolve hired guards into an organized royal army.

### Ranks

- Recruit.
- Soldier or Archer specialization.
- Veteran.
- Sergeant.
- Captain.
- Royal Guard.
- Marshal.

### Promotion rules

- Minimum service or combat experience.
- Loyalty threshold.
- Required equipment.
- Available position in settlement hierarchy.
- Required building or title.
- Explicit appointment by an authorized player.

### Functional responsibilities

- Sergeants lead persistent squads.
- Captains own settlement patrol groups and defense plans.
- Royal guards prioritize the ruler and throne hall.
- Marshals coordinate captains across settlements.

### Rally communication

- Realm contributes rank, settlement and squad labels to the Rally ledger.
- Rally remains responsible for executing follow, wait, patrol, route and rally.
- Realm filters eligibility through public callbacks.
- Realm listens to order events for reports and progression.
- Captains may propagate a high-level Realm order into individual Rally service calls, with bounded group size.

### Acceptance criteria

- Rank persists through unload and restart.
- Promotion cannot bypass infrastructure or permission rules.
- Removing Realm leaves Rally tactical ownership intact.
- Rally screens remain usable without Realm presentation providers.

### Implementation status

- [x] Versioned guard military records persist settlement, rank, enlistment time, service points and loyalty.
- [x] Institutional recruits begin as Recruit after the Rally ownership transaction succeeds.
- [x] Realm publishes localized rank and settlement labels through Rally's read-only presentation registry.
- [ ] Promotion rules, combat/service progression, squads, officer responsibilities and bounded order propagation.

## Phase 6 — Lordship, multiple settlements and coronation

Goal: complete the journey from village protector to king.

### Settlement ranks

- Settlement.
- Protected village.
- Lordship.
- Town.
- Capital.

Progression considers population, valid buildings, prosperity, loyalty, military capacity and completed events.

### Expansion

- Discover another vanilla village.
- Build legitimacy independently there.
- Offer protection or complete a rescue event.
- Integrate it as an allied or vassal settlement.
- Appoint a steward or captain.
- Define the original or selected settlement as capital.

### Coronation requirements

- Minimum number of governed settlements.
- Capital rank achieved.
- Valid throne hall, treasury, council hall and military infrastructure.
- Required legitimacy and loyalty.
- Captain or marshal appointed.
- Major defensive achievement.
- Crafted ceremonial crown.
- Public ceremony at the throne or town center.

### Royal unlocks

- Realm-wide overview.
- Royal guard appointments.
- Kingdom banner and color.
- Realm-wide decrees.
- Settlement administrators.
- Treasury transfers between settlements.

### Acceptance criteria

- Crown item alone cannot grant the King title.
- Losing a requirement creates political consequences but does not silently delete the kingdom.
- Each settlement retains local state while belonging to one kingdom.
- Permissions support a ruler and delegated officers.

## Phase 7 — Prosperity, requests and realm events

Goal: make the realm react to player decisions and produce stories.

### Local events

- Food shortage.
- Broken tools or depleted armory.
- Visiting merchant.
- Missing resident.
- Illness or zombie outbreak.
- Guard misconduct.
- Dispute between residents.
- Festival request.
- Abundant harvest.

### Military events

- Reinforced pillager raid.
- Bandit threat.
- Desertion.
- Patrol disappearance.
- Attack on a vassal settlement.
- Capital siege as a late milestone.

### Political events

- Council disagreement.
- Unpopular tax response.
- Request for autonomy.
- Rival claimant.
- Loyalty crisis.
- Petition from an ungoverned village.

Events begin as server-authored objectives and choices. Custom mobs and elaborate scenes should only be added where they materially improve the event.

## Phase 8 — Multiplayer government and diplomacy

Goal: support cooperative kingdoms before competitive conquest.

### Cooperative roles

- Ruler.
- Regent.
- Marshal.
- Steward.
- Treasurer.
- Councilor.
- Citizen.

Every action uses server-side permission checks. Role changes and treasury operations are audited.

### Diplomacy

- Neutral, allied and hostile relationships.
- Trade agreements.
- Mutual defense requests.
- Peaceful vassalization.
- Shared map markers where permitted.

PvP territorial conquest remains out of scope until claims, offline protection, surrender and anti-grief rules have a complete design.

## Future possibilities

- Roads and caravan routes between settlements.
- Custom bandit factions.
- Heraldry editor and kingdom banners.
- Structured quests from council members.
- Castle sections and fortification scoring.
- Succession and regency.
- Rebellions driven by sustained low loyalty.
- Seasonal production and famine.
- Optional compatibility with economy, map and decoration mods.

## Release outline

| Release | Target |
|---|---|
| `0.1.x` | Foundation, integration contract and settlement persistence. |
| `0.2.x` | Domain Ledger and building scanner prototype. |
| `0.3.x` | Warehouse, barracks, treasury and institutional recruitment. |
| `0.4.x` | Government, council, requests and decrees. |
| `0.5.x` | Military hierarchy, squads and Rally presentation integration. |
| `0.6.x` | Multiple settlements, capital and coronation. |
| `0.7.x` | Events, prosperity and balance. |
| `1.0.0` | Complete single-player and cooperative kingdom progression. |

## Current playable foundation slice

The first Phase 1 developer slice is implemented for playtesting:

- persistent, schema-versioned settlement records attached to each server world;
- bell-anchored registration through the Domain Ledger or server command;
- live nearby counts for villagers, beds, workstations and guards;
- ruler-owned settlement naming through the Domain Ledger screen and command-based renaming;
- two-step registration preview and confirmation through the Domain Ledger;
- persistent Protector title and baseline legitimacy display;
- dynamic legitimacy changes for resident trades and cures, raid victories, local raider kills, guard recruitment and harm to residents;
- bounded legitimacy history with persistent cooldowns for repeatable rewards;
- multiple separated settlements per dimension;
- missing bells produce a recoverable status without deleting data;
- persistent resident/guard membership synchronizes server-side without dropping unloaded entities;
- rulers can recover a missing anchor onto a nearby unclaimed replacement bell;
- dedicated-server startup verified with Guard Villagers and Rally loaded together.
- registration gated by positive nearby villager reputation and a completed raid victory.
- bounded automatic/manual building registration with data-driven requirements and client outline previews;
- town center, warehouse and barracks records persist and reactivate automatically after repairs.
- active warehouses protect treasury inventories and fund transactional Rally recruitment;
- barracks and resident population provide server-enforced military capacity.
- settlement projects persist open/funded/completed/cancelled state and reserve real warehouse items.
- active armories provide consumable equipment tiers; recruitment and daily guard upkeep consume bread from the treasury.

Commands remain available as an administrative test harness. Resident membership and anchor reassignment remain Phase 1 work, alongside the additional legitimacy sources and losses listed above. The checklists above are the authoritative implementation status for Phase 0 and Phase 1.

## Definition of the first complete release

Version 1.0 is ready when a player can:

1. Earn the trust of a vanilla village.
2. Register and name it through the Domain Ledger.
3. Build and validate freeform settlement buildings.
4. Establish warehouse, barracks, armory and council infrastructure.
5. Recruit guards through settlement resources.
6. Promote guards and organize squads.
7. Issue meaningful decrees through a council.
8. Govern multiple settlements.
9. Establish a capital and complete a coronation.
10. Continue managing a stable kingdom after server restart and in cooperative multiplayer.
