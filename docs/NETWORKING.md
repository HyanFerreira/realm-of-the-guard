# Realm of the Guard Networking Contract

Realm networking carries player intent and bounded presentation data. The logical server remains authoritative for every mutation.

## Conventions

- Payload identifiers use the `realmguard` namespace and describe intent rather than implementation details.
- Payload codecs impose hard limits before strings or collections are allocated.
- Client-to-server handlers schedule work on the server thread and repeat distance, item, dimension, permission and world-state validation.
- Server-to-client payloads open or refresh presentation only; they never grant authority.
- Gameplay services own mutation logic so commands, item interactions, networking and tests share the same validation path.
- Common payload types and server receivers are registered by `RealmNetworking`; client receivers remain under the client source set.

## Settlement registration flow

```text
Ledger used on bell
        ↓
Server validates bell, local standing, raid victory and creates a 30-second preview
        ↓
Server sends open_settlement_naming
        ↓
Client submits confirm_settlement_registration
        ↓
Server validates held ledger, distance, preview, name, progression and bell again
        ↓
SettlementService performs the persistent registration
```

## Building preview flow

```text
Player requests an automatic or manual building scan
        ↓
Server validates ruler, territory, limits, overlap, catalog and block requirements
        ↓
Server stores a 30-second candidate and sends building_preview with two BlockPos values
        ↓
Client renders a temporary green bounds outline
        ↓
Player confirms or cancels
        ↓
Server revalidates ownership, overlap and requirements before persistence
        ↓
Server sends clear_building_preview
```

Building preview payloads contain fixed-size coordinates and a duration capped at 600 ticks. Interior flood-fill cells and requirement collections never cross the network boundary.

Current channels:

| Direction | Identifier | Purpose |
|---|---|---|
| S2C | `realmguard:open_settlement_naming` | Opens the authorized naming screen for a previewed bell. |
| C2S | `realmguard:confirm_settlement_registration` | Submits a bounded name and bell position for complete server-side validation. |

The settlement name is limited to `SettlementService.MAXIMUM_NAME_LENGTH` in both the client widget and packet codec. The server does not trust either client-side limit.
