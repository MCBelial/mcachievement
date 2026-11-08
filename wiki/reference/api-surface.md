# API surface

Everything here lives in the `:api` module, coordinates `io.github.mcbelial:mcachievement-api`.
The module holds contracts only — nothing in it runs, schedules, or loads, so depending on
it can never start something as a side effect.

## Obtaining the provider

MCAchievement registers its provider through Bukkit's `ServicesManager` at
`ServicePriority.Normal`. Ask for it; do not construct it.

```java
final RegisteredServiceProvider<MCAchievementProvider> registration =
        getServer().getServicesManager().getRegistration(MCAchievementProvider.class);

if (registration == null) {
    // MCAchievement is absent or not yet enabled — depend on it in plugin.yml and it
    // will be present.
    return;
}

final MCAchievementProvider achievements = registration.getProvider();
```

Declare `depend: [MCAchievement]` or `softdepend: [MCAchievement]` in your `plugin.yml` and
the ordering is handled for you.

## `MCAchievementProvider`

```java
AchievementRegistry registry();
CompletableFuture<Account> accountOf(UUID playerUuid);
CompletableFuture<List<AchievementProgress>> progressOf(Account account);
CompletableFuture<Optional<AchievementProgress>> progressOf(Account account, String achievementId);
CompletableFuture<Set<String>> unlockedOf(Account account);
CompletableFuture<Optional<AchievementProgress>> award(Account account, String achievementId);
Optional<Achievement> definition(String achievementId);
CompletableFuture<Integer> scoreOf(Account account);
```

**Every method that can touch storage returns a `CompletableFuture`, never a blocking
call.** This is not stylistic: Folia ticks regions in parallel and blocking one region
thread stalls everything in that region.

| Method | Notes |
|---|---|
| `accountOf(playerUuid)` | The account a player's progress belongs to right now: their active MCIdentity identity, or the player. Never completes exceptionally. |
| `progressOf(account)` | All progress rows for an account. |
| `progressOf(account, id)` | Empty when that account has no row for that achievement. |
| `unlockedOf(account)` | The set of unlocked achievement ids. |
| `award(account, id)` | **The one method that changes state.** The future completes when the write is durable — but the cache is updated *first*, so a read immediately after sees the unlock while the write is still in flight. |
| `definition(id)` | Synchronous, and reads only the in-memory registry — never storage. |
| `scoreOf(account)` | Total points across unlocked achievements. |

`award` returns `Optional.empty()` when the achievement id is not in the registry.

Award a player through their account, so the achievement lands on whichever identity they
are playing as:

```java
achievements.accountOf(player.getUniqueId())
        .thenCompose(account -> achievements.award(account, "explorer"));
```

## `Account`

```java
record Account(String type, UUID uuid)
```

The `account_type` + `account_uuid` pair MCEconomy keys wallets by. `AccountTypes` names the
agreed types — `player`, `identity`, `clan` — and any other lower-case snake_case type of up
to 50 characters is accepted for a plugin's own owners. `Account.player(uuid)` builds a
player account. The same UUID under two types is two accounts. See
[Accounts and storage](../information/accounts-and-storage.md).

## `Achievement`

An immutable record. Text is stored as **translation keys**, never as resolved strings.

```java
record Achievement(
    String id,
    AchievementCategory category,
    String nameKey,
    String descriptionKey,
    String iconKey,
    int points,
    boolean hidden
)
```

| Member | Notes |
|---|---|
| `GLOBAL_ID` | The constant `"global"`. An achievement with this id applies to every player. |
| `isGlobal()` | Whether the id is `GLOBAL_ID`. |
| `withPoints(int)` | Returns a copy; returns **this** when the value is unchanged. Rejects negatives. |
| `derivedId()` | A stable `UUID` from the id — `UUID.nameUUIDFromBytes("mcachievement:" + id)`. Useful for per-achievement data in a consumer's own storage. |

The compact constructor rejects a null or blank `id`, a null `category` or any of the three
key fields, and negative `points`.

## `AchievementProgress`

```java
record AchievementProgress(
    Account account,
    String achievementId,
    int tier,
    Optional<Instant> unlockedAt
)
```

| Member | Notes |
|---|---|
| `locked(account, id)` | Factory for tier `0` with no unlock time. |
| `isUnlocked()` | Whether `unlockedAt` is present. |
| `advanced(Instant)` | One tier higher. |
| `unlockedAt(int tier, Instant)` | Sets the tier, keeping the **first** unlock time if one is already set — re-awarding does not move it. |

`unlockedAt` is never null; use `Optional.empty()`.

## `AchievementCategory`

```java
enum AchievementCategory {
    PROGRESSION("progression"),
    EXPLORATION("exploration"),
    COMBAT("combat"),
    GATHERING("gathering"),
    SPECIAL("special");
}
```

`getCode()` returns the stable lowercase string — the form to persist and to put in a
config. `fromCode(code)` returns **`null`** for an unknown code rather than throwing, so a
config written against a newer build degrades to "no category" instead of failing to load.

## `AchievementRegistry`

```java
CompletableFuture<List<Achievement>> load();
List<Achievement> all();
Optional<Achievement> find(String achievementId);
List<Achievement> byCategory(AchievementCategory category);
int scoreOf(Iterable<String> unlockedAchievementIds);
```

`all`, `find`, `byCategory`, and `scoreOf` read the already-loaded in-memory registry and do
not touch storage. `load()` is idempotent — concurrent callers share one load.

## `AchievementStore`

An abstract class, and **not** part of the consumer API. It is the extension point for a
storage backend, and platform code reaches it only through
`io.github.mcbelial.mcachievement.common.AchievementStorage`. See
[Architecture](../information/architecture.md#the-storage-boundary).

## Translation keys

`nameKey`, `descriptionKey`, and `iconKey` are keys, not text, so a plugin that renders an
achievement can look them up in its own language files.

If you ship achievements of your own, supply the translations through a resource pack or
language file keyed on the same names.