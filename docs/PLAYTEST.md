# Realm of the Guard — Foundation Playtest

This document covers the first playable settlement-persistence slice. It is a developer playtest, not the complete Protector progression.

## Included in this build

- Domain Ledger item and recipe.
- Settlement registration preview and confirmation anchored to a village bell.
- Persistent, versioned settlement records stored per dimension.
- Live inspection of villagers, beds, workstations and Guard Villagers guards within 32 blocks.
- Multiple settlements in one dimension, with a minimum 64-block separation.
- Dedicated settlement naming screen and ruler-only renaming.
- Registration requires positive nearby villager reputation and at least one persistent raid victory.
- Persistent Protector title and legitimacy from 0 to 100.
- Legitimacy reactions to local raider kills, Rally guard recruitment and harm to residents.
- Recoverable missing-anchor state: destroying the bell does not delete the settlement.
- Dedicated-server-compatible commands.

Legitimacy now has a persistent baseline, a bounded event history, repeatable-source cooldowns and the Protector title is displayed. Standing and protection gates are active; settlement recovery actions beyond replacing the original bell are not implemented yet. Commands remain available as an administrative test harness.

## Start the development client

From `realm-of-the-guard`:

```powershell
.\gradlew.bat runClient
```

The workspace expects `rally-of-the-guard` to be a sibling directory. Gradle builds and loads the current Rally checkout automatically.
The development client uses the stable offline identity `RealmTester`, preventing ownership from changing between runs.

## Test route

1. Create or load a world with cheats enabled for convenient setup.
2. Obtain the ledger from the Tools creative tab or run:

   ```text
   /give @s realmguard:domain_ledger
   ```

3. Find or place a bell, beds, villager workstations and villagers.
4. Trade with at least one villager within 32 blocks of the bell. The aggregate local reputation must be positive.
5. Win at least one raid. Registration reads Minecraft's persistent `minecraft:raid_win` player statistic.
6. Right-click the bell while holding the Domain Ledger without sneaking.
7. Confirm that chat shows a preview with center, live counts, initial Protector title and legitimacy, then opens the naming screen.
8. Within 30 seconds, enter `Oakwatch` and select **Register**.
9. Confirm that chat reports `Settlement registered`, the chosen name and the complete summary.
   The ledger interaction is consumed, so the bell itself should not ring on this click.
10. Rename it again while within 32 blocks to exercise the administrative command path:

   ```text
   /realm settlement rename Oakwatch
   ```

11. Inspect it again:

   ```text
   /realm settlement info
   ```

12. List all settlements in the current dimension:

   ```text
   /realm settlement list
   ```

13. Save and leave the world, reopen it, then repeat `info` and `list`.
14. Destroy the anchor bell and run `info`. The status should become `Bell missing — recoverable`, while the settlement remains listed.
15. Either replace the bell at the same coordinates to reactivate it automatically, or place a new bell within 8 blocks while remaining near the old center and run:

   ```text
   /realm settlement reanchor
   ```

   The settlement identity, ruler, members, legitimacy and history must remain intact at the new center.
16. Travel at least 64 blocks away and register another settlement to verify independent records. Establish positive reputation with its local villagers; the raid victory carries with the player.
17. Try to confirm a new settlement without previewing it first. Registration must be refused.
18. Let a preview expire for more than 30 seconds. Confirmation must be refused.

## Legitimacy route

Perform these actions within 32 blocks of a settlement that you govern:

1. Spawn a pillager and defeat it. Legitimacy must increase by 1.
2. Recruit a Guard Villagers guard through Rally. Legitimacy must increase by 2.
3. Hit a resident villager without killing it. Legitimacy must decrease by 2.
4. Kill a resident villager. The fatal hit must decrease legitimacy by 15.
5. Complete a trade with a resident. Legitimacy must increase by 1; immediate repeat trades remain under a 30-second settlement cooldown.
6. Cure a zombie villager within the settlement. Legitimacy must increase by 5 when conversion completes.
7. Defeat a raid centered on the settlement as one of its heroes. Legitimacy must increase by 10 and remain under a 10-minute settlement cooldown.
8. Use the ledger on the settlement bell or run `/realm settlement info` after each action to confirm the persisted total.
9. Repeat gains near 100 and losses near 0. Legitimacy must remain clamped between 0 and 100.

Actions outside the 32-block settlement radius or inside a settlement governed by another player must not change your legitimacy.

## Building route

Run these steps inside a settlement that you govern:

1. Build an enclosed warehouse with at least four blocks from `#realmguard:storage_containers` and one lectern. Its total bounds must have a volume between 20 and 32,768 blocks.
2. Stand in an open interior cell and run:

   ```text
   /realm building scan realmguard:warehouse
   ```

3. Confirm that a green outline shows the server-calculated bounds for 30 seconds, then register it with:

   ```text
   /realm building confirm
   ```

4. Run `/realm building list` and confirm that the warehouse is `active`.
5. Remove one required chest or the lectern. Within the bounded audit cycle, the building becomes `inoperable` without being deleted.
6. Replace the missing requirement. The next audit reactivates it automatically.
7. Try to select overlapping bounds; the server must refuse them.
8. For an open structure, use the manual fallback and then confirm:

   ```text
   /realm building manual realmguard:barracks <x1> <y1> <z1> <x2> <y2> <z2>
   /realm building confirm
   ```

9. Use `/realm building cancel` instead of confirming to discard a pending preview.

Built-in definitions are loaded from `data/realmguard/realmguard/buildings`. Data packs may replace them or add new identifiers.

## Institutional recruitment route

1. Register an active warehouse and place the item configured by Rally for guard hiring in one of its protected inventories.
2. Register an active barracks containing four beds, one storage container and one grindstone.
3. Register an active armory containing two storage containers, one smithing table and one grindstone.
4. Place a complete matching kit in the armory: leather armor plus stone sword, iron armor plus iron sword, or diamond armor plus diamond sword. The best complete tier is selected.
5. Maintain at least two persistent residents per military slot and place bread in the warehouse.
6. Recruit an unowned Guard Villagers guard within the settlement through Rally.
7. Confirm that the personal inventory is not charged, configured payment and one bread are removed from the warehouse, the selected armory kit is consumed and equipped, and the guard joins settlement membership.
   Rally's guard presentation should identify the new guard as `Recruit` and show the settlement name.
8. Remove the barracks grindstone or exhaust capacity/funds and repeat. Recruitment must be denied with a specific server message.
9. Attempt recruitment as a non-ruler. Rally's normal personal payment rules must remain in force.
10. As a non-ruler, try to open or break a storage block inside an active warehouse. The server must protect it.
11. Inspect the ten most recent retained treasury entries with `/realm treasury history`.

## Settlement project route

Run these commands near a settlement that you govern and that has an active warehouse:

```text
/realm project create west_wall minecraft:stone 128
/realm project fund west_wall 64
/realm project list
/realm project fund west_wall 64
/realm project complete west_wall
```

Funding may be partial, but cannot exceed the remaining requirement. Each contribution removes real items atomically from all active warehouse inventories. A fully funded project moves to `funded`; completion moves it to `completed` and permanently consumes the reservation.

To verify cancellation rollback, create and fund another project, then run:

```text
/realm project cancel road
```

Cancellation returns the entire reservation to active warehouse inventories in one transaction. If there is not enough space for the complete refund, cancellation is refused and neither inventory nor project progress changes. Debits and refunds appear in `/realm treasury history`.

## Council and decree route

1. Register a `realmguard:council_hall` containing two lecterns, one banner and four bookshelves.
2. Copy the UUID of a persistent, loaded resident with the needed profession and appoint them. Available roles are `provisions`, `armaments`, `records`, `ceremonies`, `expansion` and `works`:

   ```text
   /realm council appoint armaments <resident_uuid>
   /realm council list
   ```

3. Inspect the same resident's Realm loyalty, vanilla reputation, profession and current concern:

   ```text
   /realm resident opinion <resident_uuid>
   ```

4. With an armorer or weaponsmith in the `armaments` seat, issue `/realm decree issue military_service`. It lasts three Minecraft days, costs 5 loyalty and adds two barracks-based military slots while active.
5. With a cleric in the `ceremonies` seat, stock 8 emeralds and 32 bread, then issue `/realm decree issue festival`. Both item costs are atomic; the decree adds 10 loyalty and 5 legitimacy.
6. Inspect the remaining duration with `/realm decree status`. A settlement can have only one unexpired decree at a time.

Institutional payment, provisions and equipment are reserved before ownership, committed after ownership and restored to their exact original slots if any intermediate operation fails. Every loaded settlement also pays one bread per guard each Minecraft day; failure costs 2 legitimacy and is persisted so a restart cannot apply the same period twice.

If a settlement was created before the stable development identity was configured, stand within 32 blocks and transfer it once with:

```text
/realm settlement claim
```

This is an operator-only recovery/test command. The settlement summary must then show `Governante: Você`.

Instead of using the ledger, a named settlement can be registered around the nearest bell within eight blocks:

```text
/realm settlement register Riverstead
```

## Expected limitations

- Shift-use remains as a provisional-name fallback after previewing, primarily for development recovery.
- The ledger currently reuses Minecraft's book texture.
- Counts are a live radius snapshot, not final resident membership.
- Settlement data is stored per dimension; cross-dimensional kingdom aggregation is not implemented.
- Membership keeps up to 512 resident UUIDs and 512 guard UUIDs per settlement; unloaded members remain assigned.
- Building registration is currently command-driven; the Domain Ledger building-management screen is pending.
- Registered buildings are audited in a bounded round-robin queue. Immediate chunk-indexed dirty marking is pending.
- The initial barracks definition validates beds, storage and a grindstone; armor-stand entity requirements are not modeled yet.
- Starting military ranks are pending for the Phase 5 hierarchy.
- Standing is the aggregate vanilla reputation reported by living villagers within 32 blocks; a zero or negative total blocks registration.
- Protection currently uses the player's lifetime raid-win statistic rather than a settlement-specific battle record.
- Request, donation and hired-guard-maintenance legitimacy rewards depend on their later gameplay systems and are not active yet.

## Useful verification commands

```powershell
.\gradlew.bat test
.\gradlew.bat build
.\gradlew.bat runGameTest
.\gradlew.bat runServer --args nogui
```
