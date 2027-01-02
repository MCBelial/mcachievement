# API surface

The API is one class, `io.github.mcbelial.mcachievement.common.MCAchievementProvider`, in
`io.github.mcbelial:mcachievement-common`. The models it returns are in
`io.github.mcbelial:mcachievement-api`.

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
List<Achievement> definitions();
Optional<Achievement> definition(String achievementId);
List<Achievement> definitionsIn(AchievementCategory category);
CompletableFuture<Account> accountOf(UUID playerUuid);
CompletableFuture<List<AchievementProgress>> progressOf(Account account);
CompletableFuture<List<AchievementProgress>> everyProgressOf(Account account);
CompletableFuture<Optional<AchievementProgress>> progressOf(Account account, String achievementId);
CompletableFuture<Set<String>> unlockedOf(Account account);
CompletableFuture<Integer> scoreOf(Account account);
CompletableFuture<Optional<AchievementProgress>> award(Account account, String achievementId);
CompletableFuture<Void> unload(Account account);
CompletableFuture<Void> count(Account account, TriggerType type, String target, int amount);
CompletableFuture<Void> flush();
CompletableFuture<Void> save(Achievement achievement);
CompletableFuture<Boolean> delete(String achievementId);
CompletableFuture<Void> reload();
CompletableFuture<Boolean> revoke(Account account, String achievementId);
CompletableFuture<List<String>> reward(Account account, Achievement achievement);
```

**Every method that can touch storage returns a `CompletableFuture`, never a blocking
call.** This is not stylistic: Folia ticks regions in parallel and blocking one region
thread stalls everything in that region.

| Method | Notes |
|---|---|
| `definitions()`, `definitionsIn(category)` | Read from memory, sorted by id. |
| `accountOf(playerUuid)` | The account a player's progress belongs to: the player. Never completes exceptionally. |
| `progressOf(account)` | All progress rows for an account, in the player's current realm. |
| `everyProgressOf(account)` | The rows of every realm, also of an offline player. Call `unload` afterwards for a player who is offline. |
| `progressOf(account, id)` | Empty when that account has no row for that achievement. |
| `unlockedOf(account)` | The set of unlocked achievement ids. |
| `award(account, id)` | Unlocks and gives the rewards. The future completes when the write is durable — but the cache is updated *first*, so a read immediately after sees the unlock while the write is still in flight. |
| `definition(id)` | Synchronous, reads memory only. |
| `count(account, type, target, amount)` | Counts towards every achievement with this trigger. In memory until an unlock or `flush`. |
| `flush()` | Writes the counts the storage does not have. MCAchievement calls it every 30 seconds. |
| `save(achievement)`, `delete(id)` | Creates or replaces, and deletes with its progress. |
| `reload()` | Reads the definitions again. |
| `revoke(account, id)` | Deletes the record in the current realm. |
| `reward(account, achievement)` | Runs the rewards again and answers one line each. |
| `scoreOf(account)` | Total points across unlocked achievements. |
| `unload(account)` | Writes what the storage does not have yet, then drops the account from memory. For accounts of your own that go away. |

`award` returns `Optional.empty()` when the achievement id is unknown, already unlocked, or the player's realm is not known.

Permissions are not checked by these methods.

Award a player through their account:

```java
achievements.accountOf(player.getUniqueId())
        .thenCompose(account -> achievements.award(account, "explorer"));
```

## `Account`

```java
io.github.mcengine.mclibs.api.account.Account(String type, UUID uuid)
```

The `account_type` + `account_uuid` pair every account-keyed plugin uses. It comes from
MCLibs, so compile against `io.github.mcengine:mclibs-api` as well. Any lower-case
snake_case type of up to 50 characters is accepted, such as `clan` for a plugin's own owners.
`Account.player(uuid)` builds a player account. The same UUID under two types is two accounts. See
[Accounts and storage](../information/accounts-and-storage.md).

## `Achievement`

An immutable record.

```java
record Achievement(
    String id,
    AchievementCategory category,
    String name,
    String description,
    String icon,
    int points,
    boolean hidden,
    Trigger trigger,
    int goal,
    List<Reward> rewards
)
record Trigger(TriggerType type, String target)   // KILL, BREAK, CRAFT, FISH, JOIN, MANUAL; empty target is any
record Reward(String tool, Map<String, Object> arguments)
```

`id` is 1 to 64 lower-case letters, digits and underscores, and never changes. `name` may change. `points` is 0 or more
and `goal` 1 or more.

## `AchievementProgress`

```java
record AchievementProgress(
    Account account,
    String achievementId,
    String scope,
    int count,
    Optional<Instant> unlockedAt
)
```

| Member | Notes |
|---|---|
| `scope` | The realm id, empty without MCRealm. |
| `locked(account, id, scope)` | Factory for count `0` with no unlock time. |
| `isUnlocked()` | Whether `unlockedAt` is present. |
| `counted(n)`, `unlockedAt(goal, when)` | Copies. The **first** unlock time is kept. |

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

## `AchievementStore`

An interface, and **not** part of the consumer API. It is the extension point for a
storage backend, and server code reaches it only through
`io.github.mcbelial.mcachievement.common.AchievementStorage`. See
[Architecture](../information/architecture.md#the-storage-boundary).
